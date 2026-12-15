@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.myshelf.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myshelf.data.repository.AuthRepository
import com.example.myshelf.data.repository.BookRepository
import com.example.myshelf.data.repository.CatalogRepository
import com.example.myshelf.domain.AuthState
import com.example.myshelf.domain.Book
import com.example.myshelf.domain.BookStatus
import com.example.myshelf.domain.CatalogBook
import com.example.myshelf.domain.Genre
import com.example.myshelf.ui.LoadState
import com.example.myshelf.util.toUserMessage
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeRow(
    val category: String,
    val title: String,
    val items: List<CatalogBook>,
    val error: String?
)

data class HomeUiState(
    val rows: List<HomeRow> = emptyList(),
    val continueReading: List<Book> = emptyList(),
    val userName: String? = null,
    val refreshing: Boolean = false
)

class HomeViewModel(
    private val catalog: CatalogRepository,
    books: BookRepository,
    auth: AuthRepository
) : ViewModel() {

    private val rowDefs: List<Pair<String, String>> =
        listOf("Trending today" to CatalogRepository.TRENDING) +
            listOf(Genre.FANTASY, Genre.SCI_FI, Genre.MYSTERY, Genre.CLASSIC, Genre.ROMANCE)
                .map { it.label to CatalogRepository.SUBJECT_PREFIX + it.subject }

    private val loadStates = MutableStateFlow<Map<String, LoadState>>(emptyMap())
    private val refreshing = MutableStateFlow(false)
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val rowsFlow: Flow<List<List<CatalogBook>>> =
        combine(rowDefs.map { catalog.observeCategory(it.second) }) { it.toList() }

    val uiState: StateFlow<HomeUiState> = combine(
        rowsFlow, loadStates, books.observeBooks(), auth.authState, refreshing
    ) { lists, states, shelf, authState, isRefreshing ->
        HomeUiState(
            rows = rowDefs.mapIndexed { index, (title, category) ->
                HomeRow(category, title, lists[index], (states[category] as? LoadState.Error)?.message)
            },
            continueReading = shelf.filter { it.status == BookStatus.READING }.take(10),
            userName = (authState as? AuthState.SignedIn)?.let { it.displayName.ifBlank { it.email.substringBefore('@') } },
            refreshing = isRefreshing
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun refresh(force: Boolean) {
        viewModelScope.launch {
            refreshing.value = force
            val errors = rowDefs.map { (_, category) -> async { loadCategory(category, force) } }
                .awaitAll()
                .filterNotNull()
            refreshing.value = false
            errors.firstOrNull()?.let { _messages.tryEmit(it) }
        }
    }

    fun retry(category: String) {
        viewModelScope.launch { loadCategory(category, true) }
    }

    private suspend fun loadCategory(category: String, force: Boolean): String? {
        setState(category, LoadState.Loading)
        val error = catalog.refresh(category, force).exceptionOrNull()?.toUserMessage()
        setState(category, error?.let { LoadState.Error(it) })
        return error
    }

    private fun setState(category: String, state: LoadState?) {
        loadStates.update { if (state == null) it - category else it + (category to state) }
    }
}
