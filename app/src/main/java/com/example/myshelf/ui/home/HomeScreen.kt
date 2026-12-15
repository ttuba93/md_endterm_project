package com.example.myshelf.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myshelf.ui.AppViewModelProvider
import com.example.myshelf.ui.components.BookTile
import com.example.myshelf.ui.components.CatalogBookRow
import com.example.myshelf.ui.components.ErrorView
import com.example.myshelf.ui.components.SectionHeader
import com.example.myshelf.ui.components.SkeletonRow
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onSearch: () -> Unit,
    onCatalogBook: (String) -> Unit,
    onShelfBook: (String) -> Unit,
    vm: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { vm.refresh(force = false) }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = { vm.refresh(force = true) },
            modifier = Modifier.padding(padding).fillMaxSize()
        ) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                item { HomeHeader(state.userName, onSearch) }

                if (state.continueReading.isNotEmpty()) {
                    item {
                        Column {
                            SectionHeader("Continue reading")
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(state.continueReading, key = { it.id }) { book ->
                                    BookTile(
                                        title = book.title,
                                        author = book.author,
                                        coverUrl = book.coverUrl,
                                        onClick = { onShelfBook(book.id) },
                                        modifier = Modifier.width(120.dp),
                                        progress = if (book.pagesTotal != null) book.progress else null
                                    )
                                }
                            }
                        }
                    }
                }

                items(state.rows, key = { it.category }) { row ->
                    Column {
                        SectionHeader(row.title)
                        when {
                            row.items.isNotEmpty() ->
                                CatalogBookRow(row.items, onClick = { onCatalogBook(it.workKey) })
                            row.error != null ->
                                ErrorView(row.error, onRetry = { vm.retry(row.category) })
                            else -> SkeletonRow()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(userName: String?, onSearch: () -> Unit) {
    val greeting = remember {
        when (LocalTime.now().hour) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 20.dp)) {
        Text(
            text = if (userName != null) "$greeting, $userName" else "Discover your next book",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            "What will you read today?",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        Surface(
            onClick = onSearch,
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
                Text("Search books and authors", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
