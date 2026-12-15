package com.example.myshelf.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myshelf.ui.AppViewModelProvider
import com.example.myshelf.ui.components.RatingBar
import com.example.myshelf.ui.components.ShelfCardSurface
import java.util.Locale

@Composable
fun StatsScreen(vm: StatsViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Reading stats", style = MaterialTheme.typography.headlineMedium)

            ShelfCardSurface {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Box(Modifier.size(110.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { (state.readThisYear.toFloat() / state.goal).coerceIn(0f, 1f) },
                            modifier = Modifier.size(110.dp),
                            strokeWidth = 10.dp,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.background,
                            strokeCap = StrokeCap.Round
                        )
                        Text("${state.readThisYear}/${state.goal}", style = MaterialTheme.typography.titleLarge)
                    }
                    Column {
                        Text("Yearly goal", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (state.readThisYear >= state.goal) "Goal reached!" else "${state.goal - state.readThisYear} books to go",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberCard("Streak", "${state.streak} d", Modifier.weight(1f))
                NumberCard("Books read", "${state.booksRead}", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberCard("Hours read", String.format(Locale.US, "%.1f", state.totalMinutes / 60.0), Modifier.weight(1f))
                NumberCard("Pages", "${state.totalPages}", Modifier.weight(1f))
            }

            ShelfCardSurface {
                Text("Last 7 days (minutes)", style = MaterialTheme.typography.titleMedium)
                WeeklyChart(state.weekly, Modifier.padding(top = 12.dp))
            }

            ShelfCardSurface {
                Text("Average rating", style = MaterialTheme.typography.titleMedium)
                if (state.avgRating == 0.0) {
                    Text("No rated books yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        RatingBar(rating = Math.round(state.avgRating).toInt())
                        Text(String.format(Locale.US, "  %.1f / 5", state.avgRating), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            if (state.formatCounts.isNotEmpty()) {
                ShelfCardSurface {
                    Text("Paper, e-book or audio", style = MaterialTheme.typography.titleMedium)
                    val max = state.formatCounts.values.maxOrNull() ?: 1
                    state.formatCounts.forEach { (format, count) -> BarRow(format.label, count, max) }
                }
            }
            if (state.genreCounts.isNotEmpty()) {
                ShelfCardSurface {
                    Text("Favourite genres", style = MaterialTheme.typography.titleMedium)
                    val max = state.genreCounts.values.maxOrNull() ?: 1
                    state.genreCounts.forEach { (genre, count) -> BarRow(genre.label, count, max) }
                }
            }
        }
    }
}

@Composable
private fun NumberCard(label: String, value: String, modifier: Modifier = Modifier) {
    ShelfCardSurface(modifier) {
        Text(value, style = MaterialTheme.typography.headlineMedium)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun WeeklyChart(days: List<DayMinutes>, modifier: Modifier = Modifier) {
    val max = (days.maxOfOrNull { it.minutes } ?: 0).coerceAtLeast(1)
    Row(
        modifier.fillMaxWidth().height(150.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        days.forEach { day ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                Text(if (day.minutes > 0) "${day.minutes}" else "", style = MaterialTheme.typography.labelSmall)
                Box(
                    Modifier
                        .padding(vertical = 4.dp)
                        .width(22.dp)
                        .height((90 * day.minutes / max).coerceAtLeast(4).dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (day.minutes > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background)
                )
                Text(day.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun BarRow(label: String, count: Int, max: Int) {
    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.width(120.dp), style = MaterialTheme.typography.bodyMedium)
        LinearProgressIndicator(
            progress = { count.toFloat() / max },
            modifier = Modifier.weight(1f).height(10.dp).clip(CircleShape),
            color = MaterialTheme.colorScheme.onBackground,
            trackColor = MaterialTheme.colorScheme.background
        )
        Text("  $count", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
