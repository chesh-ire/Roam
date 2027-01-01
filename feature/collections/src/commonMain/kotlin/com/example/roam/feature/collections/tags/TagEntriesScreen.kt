package com.example.roam.feature.collections.tags

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.example.roam.core.designsystem.component.RoamEntryItem
import com.example.roam.core.designsystem.theme.RoamTheme
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private val ReadableWidth = 720.dp

@Composable
fun TagEntriesScreen(
    tagId: String,
    onOpenEntry: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TagEntriesViewModel = koinViewModel { parametersOf(tagId) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val entries = uiState.entries
    Box(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.TopCenter) {
        when (entries) {
            LoadState.Loading -> Unit
            LoadState.Failed -> MessageScreen("Tag", "These entries couldn't be opened. Go back and try again.")
            is LoadState.Ready ->
                if (entries.value.isEmpty()) {
                    MessageScreen(uiState.tagName ?: "Tag", "No entries carry this tag.")
                } else {
                    LazyColumn(
                        modifier = Modifier.widthIn(max = ReadableWidth).fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = RoamTheme.spacing.lg, vertical = RoamTheme.spacing.md),
                    ) {
                        item("header") {
                            Text("# ${uiState.tagName.orEmpty()}", Modifier.semantics { heading() }, style = RoamTheme.typography.display, color = RoamTheme.colors.textPrimary)
                        }
                        items(entries.value, key = { it.id }) { entry ->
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
}
