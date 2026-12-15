@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.myshelf.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myshelf.data.repository.AuthRepository
import com.example.myshelf.data.repository.BookRepository
import com.example.myshelf.data.repository.DEFAULT_YEARLY_GOAL
import com.example.myshelf.data.repository.ProfileRepository
import com.example.myshelf.data.repository.ReadingSessionRepository
import com.example.myshelf.domain.BookFormat
import com.example.myshelf.domain.BookStatus
import com.example.myshelf.domain.Genre
import com.example.myshelf.util.calculateStreak
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class DayMinutes(val label: String, val minutes: Int)

data class StatsUiState(
    val streak: Int = 0,
    val goal: Int = DEFAULT_YEARLY_GOAL,
    val readThisYear: Int = 0,
    val weekly: List<DayMinutes> = emptyList(),
    val totalMinutes: Int = 0,
    val totalPages: Int = 0,
    val booksRead: Int = 0,
    val avgRating: Double = 0.0,
    val formatCounts: Map<BookFormat, Int> = emptyMap(),
    val genreCounts: Map<Genre, Int> = emptyMap()
)

class StatsViewModel(
    books: BookRepository,
    sessions: ReadingSessionRepository,
    profiles: ProfileRepository,
    auth: AuthRepository
) : ViewModel() {

    val uiState: StateFlow<StatsUiState> = combine(
        books.observeBooks(),
        sessions.observeSessions(),
        auth.ownerId.flatMapLatest { profiles.observe(it) }
    ) { allBooks, allSessions, profile ->
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val year = today.year
        val read = allBooks.filter { it.status == BookStatus.READ }
        val rated = read.filter { it.rating > 0 }
        StatsUiState(
            streak = calculateStreak(allSessions.map { it.startedAt }),
            goal = profile?.yearlyGoal ?: DEFAULT_YEARLY_GOAL,
            readThisYear = read.count { it.finishedYear == year },
            weekly = (6 downTo 0).map { back ->
                val day = today.minusDays(back.toLong())
                val seconds = allSessions
                    .filter { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() == day }
                    .sumOf { it.durationSec }
                DayMinutes(day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()), seconds / 60)
            },
            totalMinutes = allSessions.sumOf { it.durationSec } / 60,
            totalPages = allSessions.sumOf { it.pagesRead },
            booksRead = read.size,
            avgRating = if (rated.isEmpty()) 0.0 else rated.map { it.rating }.average(),
            formatCounts = BookFormat.entries.associateWith { f -> allBooks.count { it.format == f } }
                .filterValues { it > 0 },
            genreCounts = allBooks.groupingBy { it.genre }.eachCount()
                .entries.sortedByDescending { it.value }.take(5).associate { it.key to it.value }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())
}
