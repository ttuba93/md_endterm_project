package com.example.myshelf.ui.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myshelf.domain.Book
import com.example.myshelf.domain.BookFormat
import com.example.myshelf.domain.BookStatus
import com.example.myshelf.domain.Genre
import com.example.myshelf.ui.AppViewModelProvider
import com.example.myshelf.ui.components.AppTextField
import com.example.myshelf.ui.components.BackTopBar
import com.example.myshelf.ui.components.LoadingView
import com.example.myshelf.ui.components.PillSelector
import com.example.myshelf.ui.components.RatingBar
import com.example.myshelf.ui.components.YellowButton
import androidx.compose.material3.Text

@Composable
fun EditBookScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    vm: EditBookViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by vm.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { BackTopBar(onBack, if (state.existing == null) "Add book" else "Edit book") },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (!state.loaded) {
            LoadingView(Modifier.padding(padding))
        } else {
            EditForm(state.existing, onSave = vm::save, onDone = onDone, modifier = Modifier.padding(padding))
        }
    }
}

@Composable
private fun EditForm(
    existing: Book?,
    onSave: (String, String, Genre, BookFormat, BookStatus, Int, String, Int?, () -> Unit) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    var title by rememberSaveable { mutableStateOf(existing?.title ?: "") }
    var author by rememberSaveable { mutableStateOf(existing?.author ?: "") }
    var genre by rememberSaveable { mutableStateOf(existing?.genre ?: Genre.OTHER) }
    var format by rememberSaveable { mutableStateOf(existing?.format ?: BookFormat.PAPER) }
    var status by rememberSaveable { mutableStateOf(existing?.status ?: BookStatus.PLANNED) }
    var rating by rememberSaveable { mutableStateOf(existing?.rating ?: 0) }
    var quote by rememberSaveable { mutableStateOf(existing?.quote ?: "") }
    var pagesText by rememberSaveable { mutableStateOf(existing?.pagesTotal?.toString() ?: "") }
    var titleError by rememberSaveable { mutableStateOf<String?>(null) }
    var pagesError by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AppTextField(title, { title = it; titleError = null }, "Title *", error = titleError)
        AppTextField(author, { author = it }, "Author")
        AppTextField(
            pagesText, { pagesText = it.filter(Char::isDigit).take(5); pagesError = null },
            "Number of pages", error = pagesError, keyboardType = KeyboardType.Number
        )

        Text("Genre", style = MaterialTheme.typography.titleMedium)
        PillSelector(Genre.entries, genre, { it.label }, { genre = it }, Modifier.fillMaxWidth())
        Text("Format", style = MaterialTheme.typography.titleMedium)
        PillSelector(BookFormat.entries, format, { it.label }, { format = it })
        Text("Status", style = MaterialTheme.typography.titleMedium)
        PillSelector(BookStatus.entries, status, { it.label }, { status = it })

        if (status == BookStatus.READ) {
            Text("Your rating", style = MaterialTheme.typography.titleMedium)
            RatingBar(rating = rating, onRatingChange = { rating = it })
        }

        AppTextField(quote, { quote = it }, "Favourite quote or note", singleLine = false, minLines = 3)

        YellowButton(if (existing == null) "Add to shelf" else "Save changes", {
            val pages = pagesText.toIntOrNull()
            titleError = if (title.isBlank()) "Title is required" else null
            pagesError = when {
                pagesText.isNotEmpty() && (pages == null || pages !in 1..10000) -> "Enter a number from 1 to 10000"
                else -> null
            }
            if (titleError == null && pagesError == null) {
                onSave(title, author, genre, format, status, if (status == BookStatus.READ) rating else 0, quote, pages, onDone)
            }
        })
    }
}
