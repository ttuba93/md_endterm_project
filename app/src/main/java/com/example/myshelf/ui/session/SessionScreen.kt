package com.example.myshelf.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myshelf.ui.AppViewModelProvider
import com.example.myshelf.ui.components.AppTextField
import com.example.myshelf.ui.components.BackTopBar
import com.example.myshelf.ui.components.BookCover
import com.example.myshelf.ui.components.LoadingView
import com.example.myshelf.ui.components.YellowButton
import com.example.myshelf.util.formatDuration

@Composable
fun SessionScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    vm: SessionViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var pagesText by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(state.done) { if (state.done) onDone() }

    Scaffold(
        topBar = { BackTopBar(onBack, "Reading session") },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        val book = state.book
        if (book == null) {
            LoadingView(Modifier.padding(padding))
        } else {
            Column(
                Modifier.padding(padding).fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
            ) {
                BookCover(book.largeCoverUrl, book.title, Modifier.width(130.dp), corner = 14.dp)
                Text(book.title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Text(
                    formatDuration(state.elapsedSec),
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold
                )
                when (state.phase) {
                    SessionPhase.IDLE -> YellowButton("Start reading", vm::start)
                    SessionPhase.RUNNING -> YellowButton("Finish session", vm::stop)
                    SessionPhase.FINISHING -> Text(
                        "Saving your session...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (state.phase == SessionPhase.FINISHING) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Great job!") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("You read for ${formatDuration(state.elapsedSec)}. How many pages did you read?")
                    AppTextField(
                        pagesText, { pagesText = it.filter(Char::isDigit).take(4) }, "Pages",
                        error = state.error, keyboardType = KeyboardType.Number
                    )
                }
            },
            confirmButton = { TextButton(onClick = { vm.save(pagesText) }) { Text("Save") } },
            dismissButton = { TextButton(onClick = vm::discard) { Text("Discard") } }
        )
    }
}
