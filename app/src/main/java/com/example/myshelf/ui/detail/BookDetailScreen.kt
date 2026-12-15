package com.example.myshelf.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myshelf.domain.Book
import com.example.myshelf.domain.BookStatus
import com.example.myshelf.domain.ReadingSession
import com.example.myshelf.ui.AppViewModelProvider
import com.example.myshelf.ui.components.BackTopBar
import com.example.myshelf.ui.components.BookCover
import com.example.myshelf.ui.components.EmptyView
import com.example.myshelf.ui.components.InfoPill
import com.example.myshelf.ui.components.LoadingView
import com.example.myshelf.ui.components.PillChip
import com.example.myshelf.ui.components.RatingBar
import com.example.myshelf.ui.components.ShelfCardSurface
import com.example.myshelf.ui.components.SoftButton
import com.example.myshelf.ui.components.YellowButton
import com.example.myshelf.util.formatDate
import com.example.myshelf.util.formatDuration

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookDetailScreen(
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onStartSession: (String) -> Unit,
    onSignIn: () -> Unit,
    vm: BookDetailViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var showDelete by rememberSaveable { mutableStateOf(false) }
    val content = state as? DetailUi.Content

    Scaffold(
        topBar = {
            BackTopBar(
                onBack = onBack,
                actions = {
                    if (content != null) {
                        IconButton(onClick = { onEdit(content.detail.book.id) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit")
                        }
                        IconButton(onClick = { showDelete = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete")
                        }
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when (val s = state) {
            DetailUi.Loading -> LoadingView(Modifier.padding(padding))
            DetailUi.NotFound -> EmptyView("Book not found", "It may have been removed.", Modifier.padding(padding))
            is DetailUi.Content -> {
                val book = s.detail.book
                Column(
                    Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        BookCover(book.largeCoverUrl, book.title, Modifier.width(150.dp), corner = 16.dp)
                    }
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(book.title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                        Text(
                            book.author,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InfoPill(book.genre.label)
                        InfoPill(book.format.label)
                        book.pagesTotal?.let { InfoPill("$it pages") }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                        BookStatus.entries.forEach { status ->
                            PillChip(status.label, book.status == status, { vm.setStatus(status) })
                        }
                    }

                    if (book.status == BookStatus.READ) {
                        ShelfCardSurface {
                            Text("Your rating", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            RatingBar(rating = book.rating, onRatingChange = vm::setRating)
                            book.finishedYear?.let {
                                Text(
                                    "Finished in $it",
                                    modifier = Modifier.padding(top = 8.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (book.pagesTotal != null && book.status != BookStatus.PLANNED) {
                        ShelfCardSurface {
                            Text(
                                "Page ${book.currentPage} of ${book.pagesTotal}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { book.progress },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                                trackColor = MaterialTheme.colorScheme.background
                            )
                        }
                    }

                    if (book.quote.isNotBlank()) {
                        ShelfCardSurface {
                            Text("Favourite quote or note", style = MaterialTheme.typography.titleMedium)
                            Text(
                                book.quote,
                                modifier = Modifier.padding(top = 8.dp),
                                style = MaterialTheme.typography.bodyLarge,
                                fontStyle = FontStyle.Italic
                            )
                        }
                    }

                    SessionsSection(
                        book = book,
                        sessions = s.detail.sessions,
                        isGuest = s.isGuest,
                        onStart = { onStartSession(book.id) },
                        onSignIn = onSignIn
                    )
                    Box(Modifier.padding(bottom = 24.dp))
                }
            }
        }
    }

    if (showDelete && content != null) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete book?") },
            text = { Text("\"${content.detail.book.title}\" and its reading sessions will be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    vm.delete(onBack)
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SessionsSection(
    book: Book,
    sessions: List<ReadingSession>,
    isGuest: Boolean,
    onStart: () -> Unit,
    onSignIn: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Reading sessions", style = MaterialTheme.typography.titleLarge)
        if (isGuest) {
            ShelfCardSurface {
                Text(
                    "Track your reading time, build a streak and see weekly stats with a free account.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(12.dp))
                SoftButton("Sign in to unlock", onSignIn)
            }
        } else {
            YellowButton("Start reading session", onStart)
            if (sessions.isEmpty()) {
                Text(
                    "No sessions for \"${book.title}\" yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            sessions.take(5).forEach { session ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatDate(session.startedAt), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "${formatDuration(session.durationSec)} • ${session.pagesRead} pages",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
