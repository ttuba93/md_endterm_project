package com.example.myshelf.ui.session

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myshelf.data.repository.BookRepository
import com.example.myshelf.data.repository.ReadingSessionRepository
import com.example.myshelf.domain.Book
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class SessionPhase { IDLE, RUNNING, FINISHING }

data class SessionUi(
    val book: Book? = null,
    val phase: SessionPhase = SessionPhase.IDLE,
    val elapsedSec: Int = 0,
    val done: Boolean = false,
    val error: String? = null
)

class SessionViewModel(
    savedState: SavedStateHandle,
    private val books: BookRepository,
    private val sessions: ReadingSessionRepository
) : ViewModel() {

    private val bookId: String = checkNotNull(savedState["bookId"])
    private val _state = MutableStateFlow(SessionUi())
    val state: StateFlow<SessionUi> = _state.asStateFlow()
    private var startedAt = 0L
    private var ticker: Job? = null

    init {
        viewModelScope.launch { _state.update { it.copy(book = books.getBook(bookId)) } }
    }

    fun start() {
        if (_state.value.phase != SessionPhase.IDLE) return
        startedAt = System.currentTimeMillis()
        _state.update { it.copy(phase = SessionPhase.RUNNING, elapsedSec = 0, error = null) }
        ticker = viewModelScope.launch {
            while (isActive) {
                delay(1000)
                _state.update { it.copy(elapsedSec = elapsed()) }
            }
        }
    }

    fun stop() {
        ticker?.cancel()
        _state.update { it.copy(phase = SessionPhase.FINISHING, elapsedSec = elapsed()) }
    }

    fun discard() {
        ticker?.cancel()
        _state.update { SessionUi(book = it.book) }
    }

    fun save(pagesText: String) {
        val pages = pagesText.toIntOrNull()
        if (pages == null || pages !in 0..5000) {
            _state.update { it.copy(error = "Enter pages from 0 to 5000") }
            return
        }
        val duration = _state.value.elapsedSec
        viewModelScope.launch {
            sessions.saveSession(bookId, startedAt, duration, pages)
            _state.update { it.copy(done = true) }
        }
    }

    private fun elapsed(): Int = ((System.currentTimeMillis() - startedAt) / 1000).toInt()
}
