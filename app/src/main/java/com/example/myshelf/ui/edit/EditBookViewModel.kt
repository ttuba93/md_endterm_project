package com.example.myshelf.ui.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myshelf.data.repository.BookRepository
import com.example.myshelf.domain.Book
import com.example.myshelf.domain.BookFormat
import com.example.myshelf.domain.BookStatus
import com.example.myshelf.domain.Genre
import com.example.myshelf.util.newId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class EditUi(val loaded: Boolean = false, val existing: Book? = null)

class EditBookViewModel(
    savedState: SavedStateHandle,
    private val books: BookRepository
) : ViewModel() {

    private val bookId: String? = savedState.get<String>("bookId")?.takeIf { it != "new" }
    private val _state = MutableStateFlow(EditUi())
    val state: StateFlow<EditUi> = _state.asStateFlow()

    init {
        viewModelScope.launch { _state.value = EditUi(true, bookId?.let { books.getBook(it) }) }
    }

    fun save(
        title: String,
        author: String,
        genre: Genre,
        format: BookFormat,
        status: BookStatus,
        rating: Int,
        quote: String,
        pages: Int?,
        onDone: () -> Unit
    ) {
        val existing = _state.value.existing
        val base = existing ?: Book(
            id = newId(), title = "", author = "", genre = genre, format = format, status = status,
            rating = 0, quote = "", finishedYear = null, pagesTotal = null, currentPage = 0,
            coverId = null, workKey = null, addedAt = System.currentTimeMillis()
        )
        val book = base.copy(
            title = title.trim(),
            author = author.trim().ifBlank { "Unknown author" },
            genre = genre,
            format = format,
            status = status,
            rating = rating,
            quote = quote.trim(),
            pagesTotal = pages,
            currentPage = pages?.let { minOf(base.currentPage, it) } ?: base.currentPage
        )
        viewModelScope.launch {
            books.save(book)
            onDone()
        }
    }
}
