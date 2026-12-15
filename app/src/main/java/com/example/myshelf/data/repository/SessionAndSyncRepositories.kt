@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.myshelf.data.repository

import com.example.myshelf.data.SettingsRepository
import com.example.myshelf.data.local.BookDao
import com.example.myshelf.data.local.ReadingSessionEntity
import com.example.myshelf.data.local.SessionDao
import com.example.myshelf.data.local.toDomain
import com.example.myshelf.data.local.toEntity
import com.example.myshelf.data.local.toRemote
import com.example.myshelf.data.remote.CloudDataSource
import com.example.myshelf.domain.ReadingSession
import com.example.myshelf.notifications.NotificationHelper
import com.example.myshelf.util.calculateStreak
import com.example.myshelf.util.newId
import com.example.myshelf.util.runCatchingNetwork
import com.example.myshelf.util.startOfTodayMillis
import com.example.myshelf.util.toUserMessage
import com.example.myshelf.work.WorkScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ReadingSessionRepository(
    private val sessionDao: SessionDao,
    private val bookDao: BookDao,
    private val auth: AuthRepository,
    private val scheduler: WorkScheduler,
    private val notifier: NotificationHelper
) {
    fun observeSessions(): Flow<List<ReadingSession>> =
        auth.ownerId.flatMapLatest { sessionDao.observeAll(it) }.map { list -> list.map { it.toDomain() } }

    suspend fun saveSession(bookId: String, startedAt: Long, durationSec: Int, pagesRead: Int) {
        val owner = auth.ownerId.value
        if (owner.isEmpty()) return
        sessionDao.insert(ReadingSessionEntity(newId(), bookId, owner, startedAt, durationSec, pagesRead))
        bookDao.get(bookId)?.let { book ->
            val moved = book.currentPage + pagesRead
            val page = book.pagesTotal?.let { minOf(moved, it) } ?: moved
            bookDao.upsert(book.copy(currentPage = page, updatedAt = System.currentTimeMillis(), pendingSync = true))
        }
        scheduler.syncNow()
        val streak = currentStreak()
        if (sessionDao.countSince(owner, startOfTodayMillis()) == 1 && streak >= 2) {
            notifier.showStreak(streak)
        }
    }

    suspend fun hasSessionToday(): Boolean {
        val owner = auth.ownerId.value
        return owner.isNotEmpty() && sessionDao.countSince(owner, startOfTodayMillis()) > 0
    }

    suspend fun currentStreak(): Int = calculateStreak(sessionDao.startTimes(auth.ownerId.value))
}

sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Running : SyncStatus
    data class Failed(val message: String) : SyncStatus
}

class SyncRepository(
    private val bookDao: BookDao,
    private val cloud: CloudDataSource,
    private val auth: AuthRepository,
    private val settings: SettingsRepository
) {
    private val mutex = Mutex()
    private val _status = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    suspend fun sync(): Result<Unit> = mutex.withLock {
        val result = runCatchingNetwork {
            val uid = auth.ownerId.value
            if (uid.isNotEmpty()) {
                _status.value = SyncStatus.Running
                push(uid)
                pull(uid)
                settings.setLastSync(System.currentTimeMillis())
            }
        }
        _status.value = result.exceptionOrNull()?.let { SyncStatus.Failed(it.toUserMessage()) } ?: SyncStatus.Idle
        result
    }

    private suspend fun push(uid: String) {
        val pending = bookDao.pending(uid)
        val deleted = pending.filter { it.isDeleted }
        val changed = pending.filterNot { it.isDeleted }
        cloud.deleteBooks(uid, deleted.map { it.id })
        deleted.forEach { bookDao.hardDelete(it.id) }
        cloud.pushBooks(uid, changed.map { it.toRemote() })
        changed.forEach { bookDao.markSynced(it.id, it.updatedAt) }
    }

    private suspend fun pull(uid: String) {
        val remote = cloud.fetchBooks(uid)
        val local = bookDao.allForOwner(uid).associateBy { it.id }
        val remoteIds = remote.map { it.id }.toSet()
        remote.forEach { item ->
            val existing = local[item.id]
            if (existing == null || (!existing.pendingSync && item.updatedAt > existing.updatedAt)) {
                bookDao.upsert(item.toEntity(uid))
            }
        }
        local.values
            .filter { !it.pendingSync && it.id !in remoteIds }
            .forEach { bookDao.hardDelete(it.id) }
    }
}
