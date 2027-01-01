package com.example.roam.feature.collections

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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.roam.core.common.LoadState
import com.example.roam.core.designsystem.component.MessageScreen
import com.example.roam.core.designsystem.component.RoamButton
import com.example.roam.core.designsystem.component.RoamButtonStyle
import com.example.roam.core.designsystem.component.RoamEmptyState
import com.example.roam.core.designsystem.component.RoamImage
import com.example.roam.core.designsystem.component.pointerCursor
import com.example.roam.core.designsystem.theme.CollectionCellMinWidth
import com.example.roam.core.designsystem.theme.LocalWindowSizeClass
import com.example.roam.core.designsystem.theme.RoamTheme
import com.example.roam.core.designsystem.theme.WindowSizeClass
import org.koin.compose.viewmodel.koinViewModel

// One comfortable column on phones and half-screen windows; a wider track on desktop lets the
// grid fit a second card rather than stretching one across the whole display.
private val ReadableWidth = 720.dp
private val WideWidth = 1080.dp

@Composable
fun CollectionsScreen(
    onOpenCollection: (String) -> Unit,
    onBrowseTags: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CollectionsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isCreating by rememberSaveable { mutableStateOf(false) }

    Box(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.TopCenter) {
        when (val state = uiState.collections) {
            LoadState.Loading -> Unit
            LoadState.Failed -> MessageScreen("Collections", "Your collections couldn't be opened. Close Roam and open it again.")
            is LoadState.Ready -> CollectionList(
                collections = state.value,
                onOpenCollection = onOpenCollection,
                onBrowseTags = onBrowseTags,
                onCreate = { isCreating = true },
            )
        }
    }

    if (isCreating) {
        CollectionEditDialog(
            title = "New collection",
            initialName = "",
            initialDescription = "",
            errorText = uiState.nameError,
            onConfirm = { name, description -> viewModel.create(name, description) { isCreating = false } },
            onDismiss = { isCreating = false; viewModel.clearError() },
        )
    }
}

@Composable
private fun CollectionList(
    collections: List<CollectionCard>,
    onOpenCollection: (String) -> Unit,
    onBrowseTags: () -> Unit,
    onCreate: () -> Unit,
) {
    val spacing = RoamTheme.spacing
    // A grid whose column count follows the available width: one card on phones, more as the
    // window grows. The header and empty state span the full row.
    val maxWidth: Dp = if (LocalWindowSizeClass.current == WindowSizeClass.Expanded) WideWidth else ReadableWidth
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = CollectionCellMinWidth),
        modifier = Modifier.widthIn(max = maxWidth).fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = spacing.lg, vertical = spacing.md),
        horizontalArrangement = Arrangement.spacedBy(spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Collections",
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = RoamTheme.typography.display,
                    color = RoamTheme.colors.textPrimary,
                )
                RoamButton("Tags", onClick = onBrowseTags, style = RoamButtonStyle.Quiet)
                RoamButton("New", onClick = onCreate, style = RoamButtonStyle.Quiet)
            }
        }
        if (collections.isEmpty()) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                RoamEmptyState(
                    title = "Chapters of your journal",
                    message = "Gather entries into trips, themes or seasons. Make your first collection whenever you like.",
                    action = { RoamButton("New collection", onClick = onCreate) },
                )
            }
        } else {
            items(collections, key = { it.id }) { collection ->
                CollectionCardItem(collection, onClick = { onOpenCollection(collection.id) })
            }
        }
    }
}

@Composable
private fun CollectionCardItem(collection: CollectionCard, onClick: () -> Unit) {
    val spacing = RoamTheme.spacing
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoamTheme.shapes.md).pointerCursor().clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        // Image-led: a wide cover sits above the title when the collection has one. The 16:9 ratio
        // is fixed so cards keep the same proportions however many columns the grid lays out.
        if (collection.coverPath != null) {
            RoamImage(
                path = collection.coverPath,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoamTheme.shapes.md),
            )
        }
        Text(
            text = "${collection.entryCount} ${if (collection.entryCount == 1) "entry" else "entries"}",
            style = RoamTheme.typography.caption,
            color = RoamTheme.colors.textSecondary,
        )
        Text(collection.name, style = RoamTheme.typography.headline, color = RoamTheme.colors.textPrimary)
        if (collection.description != null) {
            Text(
                text = collection.description,
                style = RoamTheme.typography.body,
                color = RoamTheme.colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
