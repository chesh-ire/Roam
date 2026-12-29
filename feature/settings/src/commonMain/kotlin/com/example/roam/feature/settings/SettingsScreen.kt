package com.example.roam.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.roam.core.common.formatDate
import com.example.roam.core.designsystem.component.RoamButton
import com.example.roam.core.designsystem.component.RoamButtonStyle
import com.example.roam.core.designsystem.component.RoamSectionHeader
import com.example.roam.core.designsystem.component.RoamSurface
import com.example.roam.core.designsystem.component.RoamTag
import com.example.roam.core.designsystem.theme.RoamTheme
import com.example.roam.core.domain.export.ImportConflictPolicy
import com.example.roam.core.domain.export.ImportError
import org.koin.compose.viewmodel.koinViewModel

private val ReadableWidth = 640.dp

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val spacing = RoamTheme.spacing

    Box(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = ReadableWidth).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg, vertical = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.xl),
        ) {
            Text("Settings", style = RoamTheme.typography.display, color = RoamTheme.colors.textPrimary)
            ExportSection(uiState.export, onExport = viewModel::exportJournal, onDismiss = viewModel::dismissExportStatus)
            ImportSection(uiState.import, viewModel)
        }
    }

    (uiState.import as? ImportState.Preview)?.let { preview ->
        ImportPreviewDialog(
            state = preview,
            onPolicy = viewModel::setImportPolicy,
            onConfirm = viewModel::confirmImport,
            onCancel = viewModel::dismissImport,
        )
    }
}

@Composable
private fun ExportSection(state: ExportState, onExport: () -> Unit, onDismiss: () -> Unit) {
    val spacing = RoamTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        RoamSectionHeader("Export")
        Text(
            text = "Save a portable copy of your whole journal — entries, photographs, collections and " +
                "tags — as a ZIP archive with readable Markdown and the original images.",
            style = RoamTheme.typography.body,
            color = RoamTheme.colors.textSecondary,
        )
        RoamButton(
            text = if (state == ExportState.Working) "Preparing…" else "Export journal",
            onClick = onExport,
            enabled = state != ExportState.Working,
        )
        ExportStatus(state, onDismiss)
    }
}

@Composable
private fun ExportStatus(state: ExportState, onDismiss: () -> Unit) {
    val message = when (state) {
        ExportState.Idle, ExportState.Working -> return
        is ExportState.Shared -> with(state.result) {
            buildString {
                append("Ready to save: $entryCount ")
                append(if (entryCount == 1) "entry" else "entries")
                if (mediaCount > 0) append(" and $mediaCount photos")
                append(".")
                if (missingMedia.isNotEmpty()) append(" ${missingMedia.size} photo(s) were missing and were left out.")
            }
        }
        ExportState.Empty -> "There are no entries to export yet."
        ExportState.Cancelled -> "Export cancelled."
        ExportState.Failed -> "The export couldn't be completed. Please try again."
    }
    StatusCard(message, isProblem = state == ExportState.Failed, onDismiss = onDismiss)
}

@Composable
private fun ImportSection(state: ImportState, viewModel: SettingsViewModel) {
    val spacing = RoamTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        RoamSectionHeader("Import")
        Text(
            text = "Restore a journal from a Roam export. Entries you already have are kept; anything new " +
                "is added, with duplicates imported as fresh copies so nothing is overwritten.",
            style = RoamTheme.typography.body,
            color = RoamTheme.colors.textSecondary,
        )
        val busy = state == ImportState.Preparing || state == ImportState.Restoring
        RoamButton(
            text = when (state) {
                ImportState.Preparing -> "Checking…"
                ImportState.Restoring -> "Restoring…"
                else -> "Import journal"
            },
            onClick = viewModel::chooseArchive,
            enabled = !busy,
        )
        ImportStatus(state, viewModel::dismissImport)
    }
}

@Composable
private fun ImportStatus(state: ImportState, onDismiss: () -> Unit) {
    when (state) {
        is ImportState.Done -> with(state.result) {
            val message = buildString {
                append("Imported $importedEntries ")
                append(if (importedEntries == 1) "entry" else "entries")
                if (importedMedia > 0) append(", $importedMedia photos")
                if (importedCollections > 0) append(", $importedCollections collections")
                if (importedTags > 0) append(", $importedTags tags")
                append(".")
                if (skippedEntries > 0) append(" $skippedEntries already-present ${if (skippedEntries == 1) "entry was" else "entries were"} kept as is.")
                if (missingMedia > 0) append(" $missingMedia photo(s) were missing from the archive.")
            }
            StatusCard(message, isProblem = false, onDismiss = onDismiss)
        }
        is ImportState.Invalid -> StatusCard(state.error.message(), isProblem = true, onDismiss = onDismiss)
        ImportState.Failed -> StatusCard("The import couldn't be completed. Your journal was not changed.", isProblem = true, onDismiss = onDismiss)
        else -> Unit
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImportPreviewDialog(
    state: ImportState.Preview,
    onPolicy: (ImportConflictPolicy) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val preview = state.preview
    val spacing = RoamTheme.spacing
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Import this archive?", style = RoamTheme.typography.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                val summary = buildList {
                    add("${preview.entryCount} entries")
                    add("${preview.attachmentCount} photos")
                    add("${preview.collectionCount} collections")
                    add("${preview.tagCount} tags")
                }.joinToString(" · ")
                Text(summary, style = RoamTheme.typography.body, color = RoamTheme.colors.textPrimary)
                preview.exportedAt?.let {
                    Text("Exported ${formatDate(it)}", style = RoamTheme.typography.caption, color = RoamTheme.colors.textSecondary)
                }
                if (preview.missingMedia.isNotEmpty()) {
                    Text(
                        "${preview.missingMedia.size} photo(s) are missing from the archive and will be skipped.",
                        style = RoamTheme.typography.caption,
                        color = RoamTheme.colors.textSecondary,
                    )
                }
                Text("If an entry already exists:", style = RoamTheme.typography.label, color = RoamTheme.colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    RoamTag("Keep both (import as new)", selected = state.policy == ImportConflictPolicy.ImportAsNew, onClick = { onPolicy(ImportConflictPolicy.ImportAsNew) })
                    RoamTag("Skip duplicates", selected = state.policy == ImportConflictPolicy.KeepExisting, onClick = { onPolicy(ImportConflictPolicy.KeepExisting) })
                }
            }
        },
        confirmButton = { RoamButton("Import", onConfirm) },
        dismissButton = { RoamButton("Cancel", onCancel, style = RoamButtonStyle.Quiet) },
        shape = RoamTheme.shapes.lg,
    )
}

@Composable
private fun StatusCard(message: String, isProblem: Boolean, onDismiss: () -> Unit) {
    RoamSurface(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm)) {
            Text(
                text = message,
                style = RoamTheme.typography.body,
                color = if (isProblem) RoamTheme.colors.error else RoamTheme.colors.textPrimary,
            )
            RoamButton("Dismiss", onClick = onDismiss, style = RoamButtonStyle.Quiet)
        }
    }
}

private fun ImportError.message(): String = when (this) {
    ImportError.NotAnArchive -> "That file isn't a ZIP archive."
    ImportError.MissingManifest, ImportError.MissingJournal -> "This archive isn't a Roam export."
    ImportError.UnknownFormat -> "This archive wasn't created by Roam."
    ImportError.UnsupportedVersion -> "This archive was made by a newer version of Roam. Please update to import it."
    ImportError.Malformed -> "This archive is damaged and couldn't be read."
    ImportError.UnsafePaths -> "This archive contains unsafe file paths and was rejected."
    ImportError.Unreadable -> "This archive couldn't be read."
}
