@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class, kotlinx.coroutines.FlowPreview::class)

package com.example.myshelf.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myshelf.data.repository.CatalogRepository
import com.example.myshelf.domain.CatalogBook
import com.example.myshelf.domain.Genre
import com.example.myshelf.ui.LoadState
import com.example.myshelf.util.toUserMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchUiState(
    val genre: Genre? = null,
    val results: List<CatalogBook> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val hasCategory: Boolean = false
)

class SearchViewModel(private val catalog: CatalogRepository) : ViewModel() {

    private val query = MutableStateFlow("")
    val queryText: StateFlow<String> = query.asStateFlow()
    private val genre = MutableStateFlow<Genre?>(null)
    private val load = MutableStateFlow<LoadState?>(null)

    private val category: Flow<String?> = combine(query, genre) { q, g ->
        when {
            q.trim().length >= 2 -> CatalogRepository.QUERY_PREFIX + q.trim().lowercase()
            g != null -> CatalogRepository.SUBJECT_PREFIX + g.subject
            else -> null
        }
    }.distinctUntilChanged()

    private val results: Flow<List<CatalogBook>> = category.flatMapLatest { c ->
        if (c == null) flowOf(emptyList()) else catalog.observeCategory(c)
    }

    val uiState: StateFlow<SearchUiState> = combine(genre, results, load, category) { g, r, l, c ->
        SearchUiState(
            genre = g,
            results = r,
            loading = l is LoadState.Loading,
            error = (l as? LoadState.Error)?.message,
            hasCategory = c != null
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    init {
        viewModelScope.launch {
            category.debounce(400).collectLatest { c ->
                if (c != null) run(c) else load.value = null
            }
        }
    }

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onGenreSelected(selected: Genre) {
        genre.value = if (genre.value == selected) null else selected
        query.value = ""
    }

    fun retry() {
        viewModelScope.launch { category.first()?.let { run(it, force = true) } }
    }

    private suspend fun run(category: String, force: Boolean = false) {
        load.value = LoadState.Loading
        val result = catalog.refresh(category, force)
        load.value = result.exceptionOrNull()?.let { LoadState.Error(it.toUserMessage()) }
    }
}
