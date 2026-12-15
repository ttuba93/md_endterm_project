package com.example.myshelf.data.local

import com.example.myshelf.data.remote.BookRemote
import com.example.myshelf.data.remote.DocDto
import com.example.myshelf.data.remote.WorkDto
import com.example.myshelf.domain.Book
import com.example.myshelf.domain.BookFormat
import com.example.myshelf.domain.BookStatus
import com.example.myshelf.domain.CatalogBook
import com.example.myshelf.domain.Genre
import com.example.myshelf.domain.ReadingSession
import com.example.myshelf.domain.UserProfile
import com.example.myshelf.domain.WorkDetails
import com.example.myshelf.util.toEnum

fun BookEntity.toDomain() = Book(
    id = id, title = title, author = author,
    genre = genre.toEnum(Genre.OTHER),
    format = format.toEnum(BookFormat.PAPER),
    status = status.toEnum(BookStatus.PLANNED),
    rating = rating, quote = quote, finishedYear = finishedYear,
    pagesTotal = pagesTotal, currentPage = currentPage,
    coverId = coverId, workKey = workKey, addedAt = addedAt
)

fun Book.toEntity(ownerId: String, updatedAt: Long, pendingSync: Boolean) = BookEntity(
    id = id, ownerId = ownerId, title = title, author = author,
    genre = genre.name, format = format.name, status = status.name,
    rating = rating, quote = quote, finishedYear = finishedYear,
    pagesTotal = pagesTotal, currentPage = currentPage,
    coverId = coverId, workKey = workKey, addedAt = addedAt,
    updatedAt = updatedAt, pendingSync = pendingSync, isDeleted = false
)

fun BookEntity.toRemote() = BookRemote(
    id = id, title = title, author = author, genre = genre, format = format,
    status = status, rating = rating, quote = quote, finishedYear = finishedYear,
    pagesTotal = pagesTotal, currentPage = currentPage, coverId = coverId,
    workKey = workKey, addedAt = addedAt, updatedAt = updatedAt
)

fun BookRemote.toEntity(ownerId: String) = BookEntity(
    id = id, ownerId = ownerId, title = title, author = author, genre = genre,
    format = format, status = status, rating = rating, quote = quote,
    finishedYear = finishedYear, pagesTotal = pagesTotal, currentPage = currentPage,
    coverId = coverId, workKey = workKey, addedAt = addedAt, updatedAt = updatedAt,
    pendingSync = false, isDeleted = false
)

fun ReadingSessionEntity.toDomain() = ReadingSession(id, bookId, startedAt, durationSec, pagesRead)

fun CatalogItemEntity.toDomain() = CatalogBook(workKey, title, author, coverId, year, pages)

fun DocDto.toEntity(category: String, position: Int, now: Long): CatalogItemEntity? {
    val workKey = key?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: return null
    val bookTitle = title?.takeIf { it.isNotBlank() } ?: return null
    return CatalogItemEntity(
        category = category,
        workKey = workKey,
        title = bookTitle,
        author = authorName?.firstOrNull() ?: "Unknown author",
        coverId = coverId,
        year = firstPublishYear,
        pages = numberOfPagesMedian,
        position = position,
        fetchedAt = now
    )
}

fun WorkDto.toEntity(workKey: String, now: Long) = WorkDetailsEntity(
    workKey = workKey,
    description = descriptionText(),
    subjects = subjects.orEmpty().take(12).joinToString("|"),
    fetchedAt = now
)

fun WorkDetailsEntity.toDomain() = WorkDetails(
    workKey = workKey,
    description = description,
    subjects = subjects.split("|").filter { it.isNotBlank() }
)

fun UserProfileEntity.toDomain() = UserProfile(uid, displayName, email, createdAt, yearlyGoal)

fun UserProfile.toEntity(now: Long) = UserProfileEntity(uid, displayName, email, createdAt, yearlyGoal, now)
