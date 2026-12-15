package com.example.myshelf.ui.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myshelf.domain.BookStatus
import com.example.myshelf.ui.AppViewModelProvider
import com.example.myshelf.ui.components.BackTopBar
import com.example.myshelf.ui.components.BookCover
import com.example.myshelf.ui.components.ErrorView
import com.example.myshelf.ui.components.InfoPill
import com.example.myshelf.ui.components.InlineTextButton
import com.example.myshelf.ui.components.LoadingView
import com.example.myshelf.ui.components.OutlineActionButton
import com.example.myshelf.ui.components.SoftButton
import com.example.myshelf.ui.components.YellowButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CatalogDetailScreen(
    onBack: () -> Unit,
    onOpenShelfBook: (String) -> Unit,
    onSignIn: () -> Unit,
    vm: CatalogDetailViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val item = state.item
    var expanded by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = { BackTopBar(onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (item == null) {
            LoadingView(Modifier.padding(padding))
        } else {
            Column(
                Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    BookCover(item.largeCoverUrl, item.title, Modifier.width(180.dp), corner = 16.dp)
                }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(item.title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    Text(
                        item.author,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    val meta = listOfNotNull(item.year?.toString(), item.pages?.let { "$it pages" }).joinToString(" • ")
                    if (meta.isNotEmpty()) {
                        Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                val onShelf = state.onShelf
                if (onShelf != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "On your shelf: ${onShelf.status.label}",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    SoftButton("Open on my shelf", { onOpenShelfBook(onShelf.id) })
                } else {
                    YellowButton("Want to read", { vm.addToShelf(BookStatus.PLANNED) })
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlineActionButton("Reading now", { vm.addToShelf(BookStatus.READING) }, Modifier.weight(1f))
                        OutlineActionButton("Already read", { vm.addToShelf(BookStatus.READ) }, Modifier.weight(1f))
                    }
                }

                if (state.isGuest) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Your shelf is saved on this device only.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        InlineTextButton("Sign in", onSignIn)
                    }
                }

                val details = state.details
                when {
                    details != null && details.description.isNotBlank() -> Column {
                        Text("About the book", style = MaterialTheme.typography.titleLarge)
                        Text(
                            details.description,
                            modifier = Modifier.padding(top = 8.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = if (expanded) Int.MAX_VALUE else 6,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (details.description.length > 280) {
                            TextButton(onClick = { expanded = !expanded }) {
                                Text(if (expanded) "Show less" else "Read more", color = MaterialTheme.colorScheme.onBackground)
                            }
                        }
                    }
                    state.loadingDetails -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    state.error != null && details == null -> ErrorView(state.error!!, onRetry = vm::loadDetails)
                }

                if (details != null && details.subjects.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        details.subjects.take(8).forEach { InfoPill(it) }
                    }
                }
                Box(Modifier.padding(bottom = 24.dp))
            }
        }
    }
}
