package com.example.myshelf.domain

enum class BookStatus(val label: String) {
    READING("Reading"),
    PLANNED("Want to read"),
    READ("Read")
}

enum class BookFormat(val label: String) {
    PAPER("Paper"),
    EBOOK("E-book"),
    AUDIO("Audio")
}

enum class Genre(val label: String, val subject: String) {
    FANTASY("Fantasy", "fantasy"),
    SCI_FI("Sci-Fi", "science fiction"),
    MYSTERY("Mystery", "mystery"),
    ROMANCE("Romance", "romance"),
    CLASSIC("Classics", "classic literature"),
    NONFICTION("Non-fiction", "nonfiction"),
    SELF_DEV("Self-development", "self-help"),
    TECH("Technology", "programming"),
    HISTORY("History", "history"),
    OTHER("Other", "");

    companion object {
        fun fromSubjects(subjects: List<String>): Genre {
            val text = subjects.joinToString(" ").lowercase()
            return when {
                "fantasy" in text -> FANTASY
                "science fiction" in text || "sci-fi" in text -> SCI_FI
                "mystery" in text || "detective" in text || "thriller" in text -> MYSTERY
                "romance" in text || "love stories" in text -> ROMANCE
                "classic" in text -> CLASSIC
                "self-help" in text || "self help" in text || "psychology" in text -> SELF_DEV
                "programming" in text || "computer" in text -> TECH
                "history" in text -> HISTORY
                "biograph" in text || "nonfiction" in text || "non-fiction" in text -> NONFICTION
                else -> OTHER
            }
        }
    }
}

object Covers {
    fun url(coverId: Long?, size: String): String? =
        coverId?.let { "https://covers.openlibrary.org/b/id/$it-$size.jpg" }
}

data class Book(
    val id: String,
    val title: String,
    val author: String,
    val genre: Genre,
    val format: BookFormat,
    val status: BookStatus,
    val rating: Int,
    val quote: String,
    val finishedYear: Int?,
    val pagesTotal: Int?,
    val currentPage: Int,
    val coverId: Long?,
    val workKey: String?,
    val addedAt: Long
) {
    val coverUrl: String? get() = Covers.url(coverId, "M")
    val largeCoverUrl: String? get() = Covers.url(coverId, "L")
    val progress: Float
        get() = if (pagesTotal == null || pagesTotal == 0) 0f
        else (currentPage.toFloat() / pagesTotal).coerceIn(0f, 1f)
}

data class ReadingSession(
    val id: String,
    val bookId: String,
    val startedAt: Long,
    val durationSec: Int,
    val pagesRead: Int
)

data class BookDetail(val book: Book, val sessions: List<ReadingSession>)

data class UserProfile(
    val uid: String,
    val displayName: String,
    val email: String,
    val createdAt: Long,
    val yearlyGoal: Int
)

data class CatalogBook(
    val workKey: String,
    val title: String,
    val author: String,
    val coverId: Long?,
    val year: Int?,
    val pages: Int?
) {
    val coverUrl: String? get() = Covers.url(coverId, "M")
    val largeCoverUrl: String? get() = Covers.url(coverId, "L")
}

data class WorkDetails(
    val workKey: String,
    val description: String,
    val subjects: List<String>
)

sealed interface AuthState {
    data object Guest : AuthState
    data class SignedIn(val uid: String, val email: String, val displayName: String) : AuthState
}
