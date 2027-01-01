package com.example.roam.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.roam.core.common.LoadState
import com.example.roam.core.designsystem.component.MessageScreen
import com.example.roam.core.designsystem.component.RoamButton
import com.example.roam.core.designsystem.component.RoamEmptyState
import com.example.roam.core.designsystem.component.RoamEntryItem
import com.example.roam.core.designsystem.component.RoamSectionHeader
import com.example.roam.core.designsystem.theme.LocalWindowSizeClass
import com.example.roam.core.designsystem.theme.RoamTheme
import com.example.roam.core.designsystem.theme.feedColumns

// Keeps running text off the full width of a desktop window; widens on desktop to carry two columns.
private val ReadableWidth = 640.dp
private val WideWidth = 920.dp

@Composable
fun HomeScreen(
    onOpenEntry: (String) -> Unit,
    onCapture: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = org.koin.compose.viewmodel.koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(uiState = uiState, onOpenEntry = onOpenEntry, onCapture = onCapture, modifier = modifier)
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onOpenEntry: (String) -> Unit,
    onCapture: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (val feed = uiState.feed) {
        LoadState.Loading -> Unit // a local read; a spinner would only flash
        LoadState.Failed -> MessageScreen(uiState.wordmark, "Your journal couldn't be opened. Close Roam and open it again.", modifier)
        is LoadState.Ready -> HomeContent(uiState, feed.value, onOpenEntry, onCapture, modifier)
    }
}

@Composable
private fun HomeContent(
    uiState: HomeUiState,
    feed: HomeFeed,
    onOpenEntry: (String) -> Unit,
    onCapture: () -> Unit,
    modifier: Modifier,
) {
    val spacing = RoamTheme.spacing
    val columns = LocalWindowSizeClass.current.feedColumns
    val maxWidth = if (columns > 1) WideWidth else ReadableWidth
    Column(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.xl),
        ) {
            Header(uiState, onCapture)
            if (feed.isEmpty) {
                EmptyJournal(onCapture)
            } else {
                if (feed.pinned.isNotEmpty()) {
                    Section("Pinned") {
                        EntryColumns(feed.pinned, columns, prominent = true, onOpenEntry = onOpenEntry)
                    }
                }
                if (feed.recent.isNotEmpty()) {
                    Section("Recent") {
                        EntryColumns(feed.recent, columns, prominent = false, onOpenEntry = onOpenEntry)
                    }
                }
            }
        }
    }
}

/**
 * Lays entries in [columns] columns. One column reads as a single feed; on wide windows a second
 * column fills the extra space, filling left-to-right so reading order follows the list.
 */
@Composable
private fun EntryColumns(
    entries: List<HomeEntry>,
    columns: Int,
    prominent: Boolean,
    onOpenEntry: (String) -> Unit,
) {
    val spacing = RoamTheme.spacing
    if (columns <= 1) {
        entries.forEach { entry -> Entry(entry, prominent = prominent, onOpenEntry = onOpenEntry) }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        entries.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.lg)) {
                row.forEach { entry ->
                    Column(Modifier.weight(1f)) {
                        Entry(entry, prominent = prominent, onOpenEntry = onOpenEntry)
                    }
                }
                // Keep a trailing cell empty so a lone last item stays column-aligned.
                repeat(columns - row.size) { Column(Modifier.weight(1f)) {} }
            }
        }
    }
}

@Composable
private fun Header(uiState: HomeUiState, onCapture: () -> Unit) {
    val spacing = RoamTheme.spacing
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        if (uiState.dateLine != null) {
            Text(uiState.dateLine, style = RoamTheme.typography.label, color = RoamTheme.colors.textSecondary)
        }
        Text(uiState.wordmark, Modifier.semantics { heading() }, style = RoamTheme.typography.display, color = RoamTheme.colors.textPrimary)
        Text(
            text = uiState.tagline,
            style = RoamTheme.typography.body,
            color = RoamTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        RoamButton("New entry", onClick = onCapture, modifier = Modifier.padding(top = spacing.sm))
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm)) {
        RoamSectionHeader(title)
        content()
    }
}

@Composable
private fun Entry(entry: HomeEntry, prominent: Boolean, onOpenEntry: (String) -> Unit) {
    RoamEntryItem(
        title = entry.title,
        onClick = { onOpenEntry(entry.id) },
        preview = entry.preview,
        meta = entry.meta,
        pinned = entry.pinned,
        prominent = prominent,
        imagePath = entry.imagePath,
    )
}

@Composable
private fun EmptyJournal(onCapture: () -> Unit) {
    RoamEmptyState(
        title = "Your field journal starts here",
        message = "Keep the thoughts, photographs, facts and places you want to return to. Your first entry is a good place to begin.",
        action = { RoamButton("Start your first entry", onClick = onCapture) },
    )
}
