@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.myshelf.data.repository

import com.example.myshelf.data.local.BookDao
import com.example.myshelf.data.local.ProfileDao
import com.example.myshelf.data.local.SessionDao
import com.example.myshelf.data.local.toDomain
import com.example.myshelf.data.local.toEntity
import com.example.myshelf.domain.Book
import com.example.myshelf.domain.BookDetail
import com.example.myshelf.domain.BookFormat
import com.example.myshelf.domain.BookStatus
import com.example.myshelf.domain.CatalogBook
import com.example.myshelf.domain.Genre
import com.example.myshelf.notifications.NotificationHelper
import com.example.myshelf.util.newId
import com.example.myshelf.work.WorkScheduler
import java.time.Year
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

class BookRepository(
    private val bookDao: BookDao,
    private val sessionDao: SessionDao,
    private val profileDao: ProfileDao,
    private val auth: AuthRepository,
    private val scheduler: WorkScheduler,
    private val notifier: NotificationHelper
) {
    fun observeBooks(): Flow<List<Book>> =
        auth.ownerId.flatMapLatest { bookDao.observeAll(it) }.map { list -> list.map { it.toDomain() } }

    fun observeBook(id: String): Flow<BookDetail?> =
        bookDao.observeWithSessions(id).map { row ->
            row?.takeIf { !it.book.isDeleted }?.let {
                BookDetail(
                    book = it.book.toDomain(),
                    sessions = it.sessions.sortedByDescending { s -> s.startedAt }.map { s -> s.toDomain() }
                )
            }
        }

    fun observeByWorkKey(workKey: String): Flow<Book?> =
        auth.ownerId.flatMapLatest { bookDao.observeByWorkKey(it, workKey) }.map { it?.toDomain() }

    fun observePendingCount(): Flow<Int> =
        auth.ownerId.flatMapLatest { bookDao.observePendingCount(it) }

    suspend fun getBook(id: String): Book? = bookDao.get(id)?.toDomain()

    suspend fun save(book: Book) {
        val owner = auth.ownerId.value
        val previous = bookDao.get(book.id)
        val prepared = if (book.status == BookStatus.READ) {
            book.copy(finishedYear = book.finishedYear ?: Year.now().value)
        } else {
            book.copy(rating = 0, finishedYear = null)
        }
        bookDao.upsert(
            prepared.toEntity(owner, updatedAt = System.currentTimeMillis(), pendingSync = owner.isNotEmpty())
        )
        if (owner.isNotEmpty()) {
            scheduler.syncNow()
            if (prepared.status == BookStatus.READ && previous?.status != BookStatus.READ.name) {
                val finished = bookDao.countFinished(owner, Year.now().value)
                val goal = profileDao.get(owner)?.yearlyGoal ?: DEFAULT_YEARLY_GOAL
                notifier.showGoalProgress(finished, goal)
            }
        }
    }

    suspend fun addFromCatalog(item: CatalogBook, status: BookStatus, genre: Genre) {
        save(
            Book(
                id = newId(),
                title = item.title,
                author = item.author,
                genre = genre,
                format = BookFormat.PAPER,
                status = status,
                rating = 0,
                quote = "",
                finishedYear = null,
                pagesTotal = item.pages,
                currentPage = 0,
                coverId = item.coverId,
                workKey = item.workKey,
                addedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun setStatus(id: String, status: BookStatus) {
        getBook(id)?.let { save(it.copy(status = status)) }
    }

    suspend fun setRating(id: String, rating: Int) {
        getBook(id)?.let { save(it.copy(rating = rating)) }
    }

    suspend fun delete(id: String) {
        val owner = auth.ownerId.value
        sessionDao.deleteForBook(id)
        if (owner.isEmpty()) {
            bookDao.hardDelete(id)
        } else {
            bookDao.markDeleted(id, System.currentTimeMillis())
            scheduler.syncNow()
        }
    }
}
