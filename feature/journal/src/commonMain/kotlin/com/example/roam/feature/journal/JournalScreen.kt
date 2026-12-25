package com.example.roam.feature.journal

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.roam.core.common.LoadState
import com.example.roam.core.designsystem.component.MessageScreen
import com.example.roam.core.designsystem.component.RoamListItem
import com.example.roam.core.designsystem.theme.RoamTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun JournalScreen(
    onOpenEntry: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: JournalViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    when (val state = uiState) {
        LoadState.Loading -> Unit // a local read: a spinner would only flash
        LoadState.Failed -> MessageScreen("Journal", "Your journal couldn't be opened.", modifier)
        is LoadState.Ready ->
            if (state.value.isEmpty()) {
                MessageScreen("Journal", "Your entries will appear here.", modifier)
            } else {
                EntryList(state.value, onOpenEntry, modifier)
            }
    }
}

@Composable
private fun EntryList(entries: List<EntrySummary>, onOpenEntry: (String) -> Unit, modifier: Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
        contentPadding = PaddingValues(horizontal = RoamTheme.spacing.lg, vertical = RoamTheme.spacing.md),
    ) {
        item { Text("Journal", style = RoamTheme.typography.display, color = RoamTheme.colors.textPrimary) }
        items(entries, key = { it.id }) { entry ->
            RoamListItem(
                title = entry.title,
                supportingText = entry.excerpt,
                caption = entry.caption,
                onClick = { onOpenEntry(entry.id) },
            )
        }
    }
}
