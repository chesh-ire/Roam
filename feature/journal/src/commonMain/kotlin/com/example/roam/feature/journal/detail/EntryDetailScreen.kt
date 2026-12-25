package com.example.roam.feature.journal.detail

import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.roam.core.common.LoadState
import com.example.roam.core.designsystem.component.MessageScreen
import com.example.roam.core.designsystem.component.RoamButton
import com.example.roam.core.designsystem.component.RoamButtonStyle
import com.example.roam.core.designsystem.component.RoamDivider
import com.example.roam.core.designsystem.component.RoamDividerStyle
import com.example.roam.core.designsystem.theme.RoamTheme
import com.example.roam.core.domain.richtext.RichTextDecodeResult
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.example.roam.core.designsystem.component.RoamImage
import com.example.roam.core.designsystem.component.RoamTag
import com.example.roam.feature.journal.attachment.ImageViewer
import com.example.roam.feature.journal.editor.PageWidth
import com.example.roam.feature.journal.editor.UnreadableText
import com.example.roam.feature.journal.richtext.RichTextView
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun EntryDetailScreen(
    entryId: String,
    onEdit: () -> Unit,
    onDeleted: () -> Unit,
    onOpenTag: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EntryDetailViewModel = koinViewModel { parametersOf(entryId) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isConfirmingDelete by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.isDeleted) { if (uiState.isDeleted) onDeleted() }

    when (val entry = uiState.entry) {
        LoadState.Loading -> Unit
        LoadState.Failed ->
            MessageScreen("Not opened", "This entry couldn't be read. Go back and try again.", modifier)
        is LoadState.Ready -> {
            val detail = entry.value
            when {
                detail != null -> EntryPage(
                    entry = detail,
                    collections = uiState.collections,
                    isBusy = uiState.isBusy,
                    error = uiState.error,
                    onEdit = onEdit,
                    onTogglePin = viewModel::togglePin,
                    onDelete = { isConfirmingDelete = true },
                    onOpenTag = onOpenTag,
                    onMoveToCollection = viewModel::moveToCollection,
                    modifier = modifier,
                )
                // While deleting, the entry disappears just before the screen closes.
                !uiState.isBusy && !uiState.isDeleted ->
                    MessageScreen("Not found", "This entry is no longer in your journal.", modifier)
            }
        }
    }

    if (isConfirmingDelete) {
        DeleteDialog(
            onConfirm = {
                isConfirmingDelete = false
                viewModel.delete()
            },
            onDismiss = { isConfirmingDelete = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EntryPage(
    entry: EntryDetail,
    collections: List<com.example.roam.core.domain.model.Collection>,
    isBusy: Boolean,
    error: ActionError?,
    onEdit: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    onOpenTag: (String) -> Unit,
    onMoveToCollection: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var movingCollection by remember { mutableStateOf(false) }
    val spacing = RoamTheme.spacing
    val colors = RoamTheme.colors
    val type = RoamTheme.typography
    var openedPhoto by rememberSaveable(stateSaver = DetailPhotoSaver) { mutableStateOf<DetailPhoto?>(null) }
    openedPhoto?.let { photo -> ImageViewer(photo.path, photo.caption, onClose = { openedPhoto = null }) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SelectionContainer(Modifier.weight(1f)) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .widthIn(max = PageWidth)
                    .fillMaxWidth()
                    .padding(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Text(entry.caption, style = type.caption, color = colors.textSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        Text(
                            text = entry.collectionName?.let { "In $it" } ?: "No collection",
                            style = type.caption,
                            color = colors.textSecondary,
                        )
                        RoamButton("Change", { movingCollection = true }, style = RoamButtonStyle.Quiet)
                    }
                }
                if (entry.tags.isNotEmpty()) {
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.sm), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        entry.tags.forEach { tag -> RoamTag(label = tag.name, onClick = { onOpenTag(tag.id) }) }
                    }
                }
                if (entry.title != null) {
                    Text(
                        text = entry.title,
                        modifier = Modifier.semantics { heading() },
                        style = type.display,
                        color = colors.textPrimary,
                    )
                    if (entry.content != null) RoamDivider(style = RoamDividerStyle.Stitched)
                }
                when (val content = entry.content) {
                    null -> Unit
                    is RichTextDecodeResult.Success -> RichTextView(content.document)
                    else -> UnreadableText("It is still stored safely.")
                }
                if (entry.photos.isNotEmpty()) {
                    if (entry.title != null || entry.content != null) {
                        RoamDivider(style = RoamDividerStyle.Stitched)
                    }
                    entry.photos.forEach { photo ->
                        EntryPhoto(photo, onOpen = { openedPhoto = photo })
                    }
                }
            }
        }
        if (error != null) {
            Text(
                text = when (error) {
                    ActionError.Pin -> "The pin couldn't be changed. Try again."
                    ActionError.Delete -> "The entry couldn't be deleted. Try again."
                    ActionError.Collection -> "The collection couldn't be changed. Try again."
                },
                modifier = Modifier.padding(spacing.sm).semantics { liveRegion = LiveRegionMode.Polite },
                style = type.caption,
                color = colors.error,
            )
        }
        RoamDivider()
        Row(Modifier.padding(spacing.sm), horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
            RoamButton("Edit", onEdit, style = RoamButtonStyle.Secondary, enabled = !isBusy)
            RoamButton(
                text = if (entry.isPinned) "Unpin" else "Pin",
                onClick = onTogglePin,
                style = RoamButtonStyle.Quiet,
                enabled = !isBusy,
            )
            RoamButton("Delete", onDelete, style = RoamButtonStyle.Quiet, enabled = !isBusy)
        }
    }

    if (movingCollection) {
        CollectionPicker(
            collections = collections,
            currentId = entry.collectionId,
            onPick = { movingCollection = false; onMoveToCollection(it) },
            onDismiss = { movingCollection = false },
        )
    }
}

@Composable
private fun CollectionPicker(
    collections: List<com.example.roam.core.domain.model.Collection>,
    currentId: String?,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Move to collection", style = RoamTheme.typography.title) },
        text = {
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm), verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm)) {
                RoamTag(label = "None", selected = currentId == null, onClick = { onPick(null) })
                collections.forEach { collection ->
                    RoamTag(label = collection.name, selected = collection.id == currentId, onClick = { onPick(collection.id) })
                }
            }
        },
        confirmButton = {},
        dismissButton = { RoamButton("Close", onDismiss, style = RoamButtonStyle.Quiet) },
        shape = RoamTheme.shapes.lg,
    )
}

@Composable
private fun DeleteDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete this entry?", style = RoamTheme.typography.title) },
        text = { Text("It will be removed from your journal.", style = RoamTheme.typography.body) },
        confirmButton = { RoamButton("Delete entry", onConfirm) },
        dismissButton = { RoamButton("Keep it", onDismiss, style = RoamButtonStyle.Quiet) },
        shape = RoamTheme.shapes.lg,
    )
}

@Composable
private fun EntryPhoto(photo: DetailPhoto, onOpen: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.xs)) {
        RoamImage(
            path = photo.path,
            contentDescription = photo.caption ?: "Photograph",
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .clip(RoamTheme.shapes.md)
                .clickable(role = Role.Button, onClick = onOpen),
        )
        if (photo.caption != null) {
            Text(photo.caption, style = RoamTheme.typography.caption, color = RoamTheme.colors.textSecondary)
        }
    }
}

// A photo is identified by its stable file path, which is enough to restore the open viewer.
private val DetailPhotoSaver = androidx.compose.runtime.saveable.Saver<DetailPhoto?, List<String?>>(
    save = { it?.let { photo -> listOf(photo.path, photo.caption) } },
    restore = { it.firstOrNull()?.let { path -> DetailPhoto(path!!, it.getOrNull(1)) } },
)
