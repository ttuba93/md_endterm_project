package com.example.myshelf.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query("SELECT * FROM books WHERE ownerId = :owner AND isDeleted = 0 ORDER BY updatedAt DESC")
    fun observeAll(owner: String): Flow<List<BookEntity>>

    @Transaction
    @Query("SELECT * FROM books WHERE id = :id")
    fun observeWithSessions(id: String): Flow<BookWithSessions?>

    @Query("SELECT * FROM books WHERE ownerId = :owner AND workKey = :workKey AND isDeleted = 0 LIMIT 1")
    fun observeByWorkKey(owner: String, workKey: String): Flow<BookEntity?>

    @Query("SELECT COUNT(*) FROM books WHERE ownerId = :owner AND pendingSync = 1")
    fun observePendingCount(owner: String): Flow<Int>

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun get(id: String): BookEntity?

    @Query("SELECT * FROM books WHERE ownerId = :owner")
    suspend fun allForOwner(owner: String): List<BookEntity>

    @Query("SELECT * FROM books WHERE ownerId = :owner AND pendingSync = 1")
    suspend fun pending(owner: String): List<BookEntity>

    @Query("SELECT COUNT(*) FROM books WHERE ownerId = :owner AND isDeleted = 0 AND status = 'READ' AND finishedYear = :year")
    suspend fun countFinished(owner: String, year: Int): Int

    @Upsert
    suspend fun upsert(book: BookEntity)

    @Upsert
    suspend fun upsertAll(books: List<BookEntity>)

    @Query("UPDATE books SET pendingSync = 0 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun markSynced(id: String, updatedAt: Long)

    @Query("UPDATE books SET isDeleted = 1, pendingSync = 1, updatedAt = :now WHERE id = :id")
    suspend fun markDeleted(id: String, now: Long)

    @Query("DELETE FROM books WHERE id = :id")
    suspend fun hardDelete(id: String)

    @Query("UPDATE books SET ownerId = :uid, pendingSync = 1, updatedAt = :now WHERE ownerId = ''")
    suspend fun claimGuestBooks(uid: String, now: Long)
}

@Dao
interface SessionDao {
    @Insert
    suspend fun insert(session: ReadingSessionEntity)

    @Query("SELECT * FROM reading_sessions WHERE ownerId = :owner ORDER BY startedAt DESC")
    fun observeAll(owner: String): Flow<List<ReadingSessionEntity>>

    @Query("SELECT startedAt FROM reading_sessions WHERE ownerId = :owner")
    suspend fun startTimes(owner: String): List<Long>

    @Query("SELECT COUNT(*) FROM reading_sessions WHERE ownerId = :owner AND startedAt >= :from")
    suspend fun countSince(owner: String, from: Long): Int

    @Query("DELETE FROM reading_sessions WHERE bookId = :bookId")
    suspend fun deleteForBook(bookId: String)
}

@Dao
abstract class CatalogDao {
    @Query("SELECT * FROM catalog_items WHERE category = :category ORDER BY position")
    abstract fun observeCategory(category: String): Flow<List<CatalogItemEntity>>

    @Query("SELECT * FROM catalog_items WHERE workKey = :workKey LIMIT 1")
    abstract fun observeItem(workKey: String): Flow<CatalogItemEntity?>

    @Query("SELECT MAX(fetchedAt) FROM catalog_items WHERE category = :category")
    abstract suspend fun lastFetched(category: String): Long?

    @Query("DELETE FROM catalog_items WHERE category = :category")
    abstract suspend fun clear(category: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(items: List<CatalogItemEntity>)

    @Query("DELETE FROM catalog_items WHERE fetchedAt < :before")
    abstract suspend fun deleteOlderThan(before: Long)

    @Transaction
    open suspend fun replace(category: String, items: List<CatalogItemEntity>) {
        clear(category)
        insertAll(items)
    }

    @Query("SELECT * FROM work_details WHERE workKey = :workKey")
    abstract fun observeDetails(workKey: String): Flow<WorkDetailsEntity?>

    @Query("SELECT * FROM work_details WHERE workKey = :workKey")
    abstract suspend fun getDetails(workKey: String): WorkDetailsEntity?

    @Upsert
    abstract suspend fun upsertDetails(details: WorkDetailsEntity)
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM user_profile WHERE uid = :uid")
    fun observe(uid: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE uid = :uid")
    suspend fun get(uid: String): UserProfileEntity?

    @Upsert
    suspend fun upsert(profile: UserProfileEntity)
}
