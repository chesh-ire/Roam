package com.example.roam.feature.journal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.roam.core.common.LoadState
import com.example.roam.core.designsystem.component.MessageScreen
import com.example.roam.core.designsystem.component.RoamButton
import com.example.roam.core.designsystem.component.RoamButtonStyle
import com.example.roam.core.designsystem.component.RoamEmptyState
import com.example.roam.core.designsystem.component.RoamEntryItem
import com.example.roam.core.designsystem.component.RoamSectionHeader
import com.example.roam.core.designsystem.theme.RoamTheme
import org.koin.compose.viewmodel.koinViewModel

private val ReadableWidth = 720.dp

@Composable
fun JournalScreen(
    onOpenEntry: (String) -> Unit,
    onCapture: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: JournalViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    JournalScreen(uiState = uiState, onOpenEntry = onOpenEntry, onCapture = onCapture, modifier = modifier)
}

@Composable
fun JournalScreen(
    uiState: LoadState<List<TimelineSection>>,
    onOpenEntry: (String) -> Unit,
    onCapture: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        LoadState.Loading -> Unit
        LoadState.Failed -> MessageScreen("Journal", "Your journal couldn't be opened. Close Roam and open it again.", modifier)
        is LoadState.Ready ->
            if (uiState.value.isEmpty()) {
                EmptyJournal(onCapture, modifier)
            } else {
                Timeline(uiState.value, onOpenEntry, onCapture, modifier)
            }
    }
}

@Composable
private fun Timeline(
    sections: List<TimelineSection>,
    onOpenEntry: (String) -> Unit,
    onCapture: () -> Unit,
    modifier: Modifier,
) {
    val spacing = RoamTheme.spacing
    Box(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = ReadableWidth).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = spacing.lg, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            item(key = "header") { Header(onCapture) }
            sections.forEach { section ->
                item(key = section.key) {
                    RoamSectionHeader(section.label, modifier = Modifier.padding(top = spacing.sm))
                }
                items(section.entries, key = { it.id }) { entry ->
                    RoamEntryItem(
                        title = entry.title,
                        onClick = { onOpenEntry(entry.id) },
                        preview = entry.excerpt,
                        meta = entry.meta,
                        pinned = entry.pinned,
                    )
                }
            }
        }
    }
}

@Composable
private fun Header(onCapture: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "Journal",
            modifier = Modifier.weight(1f).semantics { heading() },
            style = RoamTheme.typography.display,
            color = RoamTheme.colors.textPrimary,
        )
        RoamButton("New entry", onClick = onCapture, style = RoamButtonStyle.Quiet)
    }
}

@Composable
private fun EmptyJournal(onCapture: () -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
        verticalArrangement = Arrangement.Center,
    ) {
        RoamEmptyState(
            title = "Your journal is open",
            message = "Entries you keep will gather here, newest first. Start with whatever is on your mind.",
            action = { RoamButton("Start an entry", onClick = onCapture) },
        )
    }
}
