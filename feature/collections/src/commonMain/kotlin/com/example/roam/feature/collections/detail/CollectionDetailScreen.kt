package com.example.roam.feature.collections.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.roam.core.common.LoadState
import com.example.roam.core.designsystem.component.MessageScreen
import com.example.roam.core.designsystem.component.RoamButton
import com.example.roam.core.designsystem.component.RoamButtonStyle
import com.example.roam.core.designsystem.component.RoamDivider
import com.example.roam.core.designsystem.component.RoamEntryItem
import com.example.roam.core.designsystem.component.RoamImage
import com.example.roam.core.designsystem.component.RoamSectionHeader
import com.example.roam.core.designsystem.theme.RoamTheme
import com.example.roam.feature.collections.CollectionEditDialog
import com.example.roam.feature.collections.EntryCard
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private val ReadableWidth = 720.dp

@Composable
fun CollectionDetailScreen(
    collectionId: String,
    onOpenEntry: (String) -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CollectionDetailViewModel = koinViewModel { parametersOf(collectionId) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.isDeleted) { if (uiState.isDeleted) onDeleted() }

    when (val collection = uiState.collection) {
        LoadState.Loading -> Unit
        LoadState.Failed -> MessageScreen("Not opened", "This collection couldn't be read.", modifier)
        is LoadState.Ready -> {
            val value = collection.value
            if (value == null) {
                if (!uiState.isDeleted) MessageScreen("Not found", "This collection is no longer here.", modifier)
            } else {
                CollectionPage(value, uiState, viewModel, onOpenEntry, modifier)
            }
        }
    }
}

@Composable
private fun CollectionPage(
    collection: CollectionView,
    uiState: CollectionDetailUiState,
    viewModel: CollectionDetailViewModel,
    onOpenEntry: (String) -> Unit,
    modifier: Modifier,
) {
    val spacing = RoamTheme.spacing
    val scope = rememberCoroutineScope()
    var isEditing by remember { mutableStateOf(false) }
    var isAdding by remember { mutableStateOf(false) }
    var choosingCover by remember { mutableStateOf(false) }
    var addable by remember { mutableStateOf<List<EntryCard>>(emptyList()) }
    var covers by remember { mutableStateOf<List<CoverCandidate>>(emptyList()) }

    Box(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = ReadableWidth).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = spacing.lg, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            item("cover") {
                if (collection.coverPath != null) {
                    RoamImage(
                        path = collection.coverPath,
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoamTheme.shapes.md),
                    )
                }
            }
            item("head") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    val count = uiState.entries.size
                    Text(
                        text = "$count ${if (count == 1) "entry" else "entries"}",
                        style = RoamTheme.typography.caption,
                        color = RoamTheme.colors.textSecondary,
                    )
                    Text(collection.name, style = RoamTheme.typography.display, color = RoamTheme.colors.textPrimary)
                    if (collection.description != null) {
                        Text(collection.description, style = RoamTheme.typography.body, color = RoamTheme.colors.textSecondary)
                    }
                }
            }
            item("actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    RoamButton("Edit", { isEditing = true }, style = RoamButtonStyle.Secondary)
                    RoamButton("Add entry", { scope.launch { addable = viewModel.addableEntries(); isAdding = true } }, style = RoamButtonStyle.Quiet)
                    RoamButton("Cover", { scope.launch { covers = viewModel.coverCandidates(); choosingCover = true } }, style = RoamButtonStyle.Quiet)
                    RoamButton("Delete", viewModel::delete, style = RoamButtonStyle.Quiet)
                }
            }
            item("entries-header") { RoamSectionHeader("Entries") }
            if (uiState.entries.isEmpty()) {
                item("empty") {
                    Text("No entries yet. Add one from here or set its collection in the editor.", style = RoamTheme.typography.body, color = RoamTheme.colors.textSecondary)
                }
            } else {
                items(uiState.entries, key = { it.id }) { entry ->
                    Column {
                        RoamEntryItem(
                            title = entry.title,
                            onClick = { onOpenEntry(entry.id) },
                            preview = entry.excerpt,
                            meta = entry.meta,
                            pinned = entry.pinned,
                            showDivider = false,
                        )
                        RoamButton("Remove from collection", { viewModel.removeEntry(entry.id) }, style = RoamButtonStyle.Quiet)
                        RoamDivider()
                    }
                }
            }
        }
    }

    if (isEditing) {
        CollectionEditDialog(
            title = "Edit collection",
            initialName = collection.name,
            initialDescription = collection.description.orEmpty(),
            errorText = uiState.nameError,
            onConfirm = { name, description -> viewModel.edit(name, description); if (uiState.nameError == null) isEditing = false },
            onDismiss = { isEditing = false },
        )
    }
    if (isAdding) {
        PickerSheet(
            title = "Add an entry",
            empty = "Every entry is already here.",
            items = addable.map { it.id to it.title },
            onPick = { viewModel.addEntry(it); isAdding = false },
            onDismiss = { isAdding = false },
        )
    }
    if (choosingCover) {
        CoverSheet(
            candidates = covers,
            onPick = { viewModel.setCover(it); choosingCover = false },
            onClear = { viewModel.setCover(null); choosingCover = false },
            onDismiss = { choosingCover = false },
        )
    }
}

@Composable
private fun PickerSheet(
    title: String,
    empty: String,
    items: List<Pair<String, String>>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = RoamTheme.typography.title) },
        text = {
            if (items.isEmpty()) {
                Text(empty, style = RoamTheme.typography.body, color = RoamTheme.colors.textSecondary)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.xs)) {
                    items(items, key = { it.first }) { (id, label) ->
                        Text(
                            text = label,
                            modifier = Modifier.fillMaxWidth().clickable { onPick(id) }.padding(vertical = RoamTheme.spacing.sm),
                            style = RoamTheme.typography.body,
                            color = RoamTheme.colors.textPrimary,
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { RoamButton("Close", onDismiss, style = RoamButtonStyle.Quiet) },
        shape = RoamTheme.shapes.lg,
    )
}

@Composable
private fun CoverSheet(
    candidates: List<CoverCandidate>,
    onPick: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose a cover", style = RoamTheme.typography.title) },
        text = {
            if (candidates.isEmpty()) {
                Text("Add a photo to an entry in this collection first.", style = RoamTheme.typography.body, color = RoamTheme.colors.textSecondary)
            } else {
                androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                    columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm),
                ) {
                    gridItems(candidates, key = { it.attachmentId }) { candidate ->
                        RoamImage(
                            path = candidate.path,
                            contentDescription = "Cover option",
                            modifier = Modifier.aspectRatio(1f).clip(RoamTheme.shapes.sm).clickable { onPick(candidate.attachmentId) },
                        )
                    }
                }
            }
        },
        confirmButton = { RoamButton("Clear cover", onClear, style = RoamButtonStyle.Quiet) },
        dismissButton = { RoamButton("Close", onDismiss, style = RoamButtonStyle.Quiet) },
        shape = RoamTheme.shapes.lg,
    )
}
