package com.example.myshelf.ui.shelf

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myshelf.domain.BookStatus
import com.example.myshelf.ui.AppViewModelProvider
import com.example.myshelf.ui.components.BookTile
import com.example.myshelf.ui.components.EmptyView
import com.example.myshelf.ui.components.InlineTextButton
import com.example.myshelf.ui.components.PillSelector

@Composable
fun ShelfScreen(
    onBook: (String) -> Unit,
    onAdd: () -> Unit,
    onDiscover: () -> Unit,
    onSignIn: () -> Unit,
    vm: ShelfViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAdd,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) { Icon(Icons.Filled.Add, contentDescription = "Add book manually") }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Text(
                "My shelf",
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp),
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                "${state.total} books",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            PillSelector(
                options = BookStatus.entries,
                selected = state.tab,
                label = { "${it.label} ${state.counts[it] ?: 0}" },
                onSelected = vm::selectTab
            )
            if (state.genres.size > 1) {
                Spacer(Modifier.height(8.dp))
                PillSelector(
                    options = state.genres,
                    selected = state.genre,
                    label = { it.label },
                    onSelected = vm::selectGenre
                )
            }
            if (state.isGuest) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Saved on this device only. Sign in to back up your shelf.",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall
                        )
                        InlineTextButton("Sign in", onSignIn)
                    }
                }
            }

            if (state.books.isEmpty()) {
                val (title, subtitle) = when (state.tab) {
                    BookStatus.READING -> "Nothing in progress" to "Pick a book from your wish list or find something new."
                    BookStatus.PLANNED -> "Your wish list is empty" to "Add books you want to read next."
                    BookStatus.READ -> "No finished books yet" to "Books you finish will appear here."
                }
                EmptyView(title, subtitle, actionLabel = "Discover books", onAction = onDiscover)
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(state.books, key = { it.id }) { book ->
                        BookTile(
                            title = book.title,
                            author = book.author,
                            coverUrl = book.coverUrl,
                            onClick = { onBook(book.id) },
                            progress = if (book.status == BookStatus.READING && book.pagesTotal != null) book.progress else null
                        )
                    }
                }
            }
        }
    }
}
