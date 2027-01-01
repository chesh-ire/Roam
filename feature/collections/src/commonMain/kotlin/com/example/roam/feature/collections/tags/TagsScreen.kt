package com.example.roam.feature.collections.tags

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.roam.core.common.LoadState
import com.example.roam.core.designsystem.component.RoamButton
import com.example.roam.core.designsystem.component.RoamButtonStyle
import com.example.roam.core.designsystem.component.RoamEmptyState
import com.example.roam.core.designsystem.component.RoamTag
import com.example.roam.core.designsystem.component.RoamTextField
import com.example.roam.core.designsystem.theme.RoamTheme
import org.koin.compose.viewmodel.koinViewModel

private val ReadableWidth = 640.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagsScreen(
    onOpenTag: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TagsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val spacing = RoamTheme.spacing
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var creating by rememberSaveable { mutableStateOf(false) }

    Box(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = ReadableWidth).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Tags", Modifier.weight(1f).semantics { heading() }, style = RoamTheme.typography.display, color = RoamTheme.colors.textPrimary)
                RoamButton("New tag", { creating = true }, style = RoamButtonStyle.Quiet)
            }
            when (val tags = uiState.tags) {
                LoadState.Loading -> Unit
                LoadState.Failed -> Text("Your tags couldn't be opened. Go back and try again.", style = RoamTheme.typography.body)
                is LoadState.Ready ->
                    if (tags.value.isEmpty()) {
                        RoamEmptyState(
                            title = "Tags connect your entries",
                            message = "Label an entry in the editor, or make a tag here, and it will gather everything that shares it.",
                            action = { RoamButton("New tag", { creating = true }) },
                        )
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            tags.value.forEach { tag ->
                                RoamTag(label = tag.name, onClick = { onOpenTag(tag.id) }, onRemove = { editingId = tag.id }, onRemoveLabel = "Edit ${tag.name}")
                            }
                        }
                        Text("Tap a tag to see its entries; tap × to rename or delete.", style = RoamTheme.typography.caption, color = RoamTheme.colors.textSecondary)
                    }
            }
        }
    }

    if (creating) {
        TagNameDialog("New tag", "", uiState.error, onConfirm = { viewModel.create(it) { creating = false } }, onDismiss = { creating = false; viewModel.clearError() })
    }
    (uiState.tags as? LoadState.Ready)?.value?.find { it.id == editingId }?.let { tag ->
        TagEditDialog(
            tag = tag,
            error = uiState.error,
            onRename = { viewModel.rename(tag.id, it) { editingId = null } },
            onDelete = { viewModel.delete(tag.id) { editingId = null } },
            onDismiss = { editingId = null; viewModel.clearError() },
        )
    }
}

@Composable
private fun TagNameDialog(title: String, initial: String, error: String?, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = RoamTheme.typography.title) },
        text = { RoamTextField(name, { name = it }, label = "Name", isError = error != null, supportingText = error) },
        confirmButton = { RoamButton("Save", { onConfirm(name) }) },
        dismissButton = { RoamButton("Cancel", onDismiss, style = RoamButtonStyle.Quiet) },
        shape = RoamTheme.shapes.lg,
    )
}

@Composable
private fun TagEditDialog(tag: TagItem, error: String?, onRename: (String) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(tag.name) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit tag", style = RoamTheme.typography.title) },
        text = { RoamTextField(name, { name = it }, label = "Name", isError = error != null, supportingText = error) },
        confirmButton = { RoamButton("Rename", { onRename(name) }) },
        dismissButton = { RoamButton("Delete", onDelete, style = RoamButtonStyle.Quiet) },
        shape = RoamTheme.shapes.lg,
    )
}
