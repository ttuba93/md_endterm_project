package com.example.myshelf.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myshelf.data.repository.AuthRepository
import com.example.myshelf.data.repository.BookRepository
import com.example.myshelf.domain.AuthState
import com.example.myshelf.domain.BookDetail
import com.example.myshelf.domain.BookStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DetailUi {
    data object Loading : DetailUi
    data object NotFound : DetailUi
    data class Content(val detail: BookDetail, val isGuest: Boolean) : DetailUi
}

class BookDetailViewModel(
    savedState: SavedStateHandle,
    private val books: BookRepository,
    auth: AuthRepository
) : ViewModel() {

    private val bookId: String = checkNotNull(savedState["bookId"])

    val state: StateFlow<DetailUi> = combine(books.observeBook(bookId), auth.authState) { detail, authState ->
        if (detail == null) DetailUi.NotFound else DetailUi.Content(detail, authState is AuthState.Guest)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUi.Loading)

    fun setStatus(status: BookStatus) {
        viewModelScope.launch { books.setStatus(bookId, status) }
    }

    fun setRating(rating: Int) {
        viewModelScope.launch { books.setRating(bookId, rating) }
    }

    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            books.delete(bookId)
            onDone()
        }
    }
}
