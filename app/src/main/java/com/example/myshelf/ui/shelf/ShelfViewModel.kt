package com.example.myshelf.ui.shelf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myshelf.data.repository.AuthRepository
import com.example.myshelf.data.repository.BookRepository
import com.example.myshelf.domain.AuthState
import com.example.myshelf.domain.Book
import com.example.myshelf.domain.BookStatus
import com.example.myshelf.domain.Genre
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ShelfUiState(
    val tab: BookStatus = BookStatus.READING,
    val genre: Genre? = null,
    val books: List<Book> = emptyList(),
    val counts: Map<BookStatus, Int> = emptyMap(),
    val genres: List<Genre> = emptyList(),
    val total: Int = 0,
    val isGuest: Boolean = true
)

class ShelfViewModel(books: BookRepository, auth: AuthRepository) : ViewModel() {

    private val tab = MutableStateFlow(BookStatus.READING)
    private val genre = MutableStateFlow<Genre?>(null)

    val uiState: StateFlow<ShelfUiState> = combine(
        books.observeBooks(), tab, genre, auth.authState
    ) { all, selectedTab, selectedGenre, authState ->
        val inTab = all.filter { it.status == selectedTab }
        ShelfUiState(
            tab = selectedTab,
            genre = selectedGenre,
            books = inTab.filter { selectedGenre == null || it.genre == selectedGenre },
            counts = BookStatus.entries.associateWith { status -> all.count { it.status == status } },
            genres = inTab.map { it.genre }.distinct(),
            total = all.size,
            isGuest = authState is AuthState.Guest
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShelfUiState())

    fun selectTab(status: BookStatus) {
        tab.value = status
        genre.value = null
    }

    fun selectGenre(selected: Genre) {
        genre.value = if (genre.value == selected) null else selected
    }
}
