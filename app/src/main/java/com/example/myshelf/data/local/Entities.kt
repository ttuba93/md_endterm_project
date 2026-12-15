package com.example.myshelf.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "books", indices = [Index("ownerId")])
data class BookEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val title: String,
    val author: String,
    val genre: String,
    val format: String,
    val status: String,
    val rating: Int,
    val quote: String,
    val finishedYear: Int?,
    val pagesTotal: Int?,
    val currentPage: Int,
    val coverId: Long?,
    val workKey: String?,
    val addedAt: Long,
    val updatedAt: Long,
    val pendingSync: Boolean,
    val isDeleted: Boolean
)

@Entity(
    tableName = "reading_sessions",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("bookId"), Index("ownerId")]
)
data class ReadingSessionEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val ownerId: String,
    val startedAt: Long,
    val durationSec: Int,
    val pagesRead: Int
)

data class BookWithSessions(
    @Embedded val book: BookEntity,
    @Relation(parentColumn = "id", entityColumn = "bookId")
    val sessions: List<ReadingSessionEntity>
)

@Entity(
    tableName = "catalog_items",
    primaryKeys = ["category", "workKey"],
    indices = [Index("category")]
)
data class CatalogItemEntity(
    val category: String,
    val workKey: String,
    val title: String,
    val author: String,
    val coverId: Long?,
    val year: Int?,
    val pages: Int?,
    val position: Int,
    val fetchedAt: Long
)

@Entity(tableName = "work_details")
data class WorkDetailsEntity(
    @PrimaryKey val workKey: String,
    val description: String,
    val subjects: String,
    val fetchedAt: Long
)

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val uid: String,
    val displayName: String,
    val email: String,
    val createdAt: Long,
    val yearlyGoal: Int,
    val fetchedAt: Long
)
