package com.example.myshelf.ui.catalog

import androidx.lifecycle.SavedStateHandle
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
import com.example.myshelf.domain.WorkDetails
import com.example.myshelf.ui.LoadState
import com.example.myshelf.util.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CatalogDetailUi(
    val item: CatalogBook? = null,
    val details: WorkDetails? = null,
    val onShelf: Book? = null,
    val loadingDetails: Boolean = false,
    val error: String? = null,
    val isGuest: Boolean = true
)

class CatalogDetailViewModel(
    savedState: SavedStateHandle,
    private val catalog: CatalogRepository,
    private val books: BookRepository,
    auth: AuthRepository
) : ViewModel() {

    private val workKey: String = checkNotNull(savedState["workKey"])
    private val load = MutableStateFlow<LoadState?>(null)

    val state: StateFlow<CatalogDetailUi> = combine(
        catalog.observeItem(workKey),
        catalog.observeDetails(workKey),
        books.observeByWorkKey(workKey),
        load,
        auth.authState
    ) { item, details, onShelf, loadState, authState ->
        CatalogDetailUi(
            item = item,
            details = details,
            onShelf = onShelf,
            loadingDetails = loadState is LoadState.Loading,
            error = (loadState as? LoadState.Error)?.message,
            isGuest = authState is AuthState.Guest
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CatalogDetailUi())

    init {
        loadDetails()
    }

    fun loadDetails() {
        viewModelScope.launch {
            load.value = LoadState.Loading
            val result = catalog.refreshDetails(workKey)
            load.value = result.exceptionOrNull()?.let { LoadState.Error(it.toUserMessage()) }
        }
    }

    fun addToShelf(status: BookStatus) {
        val current = state.value
        val item = current.item ?: return
        val genre = Genre.fromSubjects(current.details?.subjects.orEmpty())
        viewModelScope.launch { books.addFromCatalog(item, status, genre) }
    }
}
