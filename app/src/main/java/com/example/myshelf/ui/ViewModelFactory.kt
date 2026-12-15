package com.example.myshelf.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.myshelf.MyShelfApp
import com.example.myshelf.ui.auth.AuthViewModel
import com.example.myshelf.ui.catalog.CatalogDetailViewModel
import com.example.myshelf.ui.detail.BookDetailViewModel
import com.example.myshelf.ui.edit.EditBookViewModel
import com.example.myshelf.ui.home.HomeViewModel
import com.example.myshelf.ui.navigation.MainViewModel
import com.example.myshelf.ui.profile.ProfileViewModel
import com.example.myshelf.ui.search.SearchViewModel
import com.example.myshelf.ui.session.SessionViewModel
import com.example.myshelf.ui.shelf.ShelfViewModel
import com.example.myshelf.ui.stats.StatsViewModel

sealed interface LoadState {
    data object Loading : LoadState
    data class Error(val message: String) : LoadState
}

private fun CreationExtras.container() =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MyShelfApp).container

object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { MainViewModel(container().authRepository) }
        initializer { AuthViewModel(container().authRepository) }
        initializer {
            HomeViewModel(container().catalogRepository, container().bookRepository, container().authRepository)
        }
        initializer { SearchViewModel(container().catalogRepository) }
        initializer {
            CatalogDetailViewModel(
                createSavedStateHandle(), container().catalogRepository,
                container().bookRepository, container().authRepository
            )
        }
        initializer { ShelfViewModel(container().bookRepository, container().authRepository) }
        initializer {
            BookDetailViewModel(createSavedStateHandle(), container().bookRepository, container().authRepository)
        }
        initializer { EditBookViewModel(createSavedStateHandle(), container().bookRepository) }
        initializer {
            SessionViewModel(createSavedStateHandle(), container().bookRepository, container().sessionRepository)
        }
        initializer {
            StatsViewModel(
                container().bookRepository, container().sessionRepository,
                container().profileRepository, container().authRepository
            )
        }
        initializer {
            ProfileViewModel(
                container().profileRepository, container().authRepository, container().settings,
                container().syncRepository, container().scheduler, container().bookRepository
            )
        }
    }
}
