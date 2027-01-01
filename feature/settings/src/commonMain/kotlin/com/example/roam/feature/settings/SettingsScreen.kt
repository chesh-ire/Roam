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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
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
            Text("Settings", Modifier.semantics { heading() }, style = RoamTheme.typography.display, color = RoamTheme.colors.textPrimary)
            AppearanceSection(uiState.preferences.theme, viewModel::setTheme)
            JournalSection(uiState.preferences.journalSort, viewModel::setJournalSort)
            StorageAndBackupSection(uiState, viewModel)
            AboutSection(uiState)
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
                if (mediaCount > 0) append(" and $mediaCount ${if (mediaCount == 1) "photo" else "photos"}")
                append(".")
                if (missingMedia.isNotEmpty()) append(" ${missingMedia.size} photo(s) were missing and were left out.")
            }
        }
        ExportState.Empty -> "There are no entries to export yet."
        ExportState.Cancelled -> "Export cancelled."
        ExportState.Failed -> "The export couldn't be completed. Check that there is free space and try again."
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
                if (importedMedia > 0) append(", $importedMedia ${if (importedMedia == 1) "photo" else "photos"}")
                if (importedCollections > 0) append(", $importedCollections collections")
                if (importedTags > 0) append(", $importedTags tags")
                append(".")
                if (skippedEntries > 0) append(" $skippedEntries already-present ${if (skippedEntries == 1) "entry was" else "entries were"} kept as is.")
                if (missingMedia > 0) append(" $missingMedia photo(s) were missing from the archive.")
            }
            StatusCard(message, isProblem = false, onDismiss = onDismiss)
        }
        is ImportState.Invalid -> StatusCard(state.error.message(), isProblem = true, onDismiss = onDismiss)
        ImportState.Failed -> StatusCard("The import couldn't be completed. Your journal was not changed. Check that there is free space and try again.", isProblem = true, onDismiss = onDismiss)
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
                    add("${preview.attachmentCount} ${if (preview.attachmentCount == 1) "photo" else "photos"}")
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
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = RoamTheme.typography.body,
                color = if (isProblem) RoamTheme.colors.error else RoamTheme.colors.textPrimary,
            )
            RoamButton("Dismiss", onClick = onDismiss, style = RoamButtonStyle.Quiet)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSection(theme: com.example.roam.core.domain.preferences.ThemePreference, onTheme: (com.example.roam.core.domain.preferences.ThemePreference) -> Unit) {
    val options = com.example.roam.core.domain.preferences.ThemePreference.entries
    Column(verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.md)) {
        RoamSectionHeader("Appearance")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm)) {
            options.forEach { option ->
                RoamTag(label = option.themeLabel(), selected = option == theme, onClick = { onTheme(option) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JournalSection(sort: com.example.roam.core.domain.usecase.SearchSort, onSort: (com.example.roam.core.domain.usecase.SearchSort) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.md)) {
        RoamSectionHeader("Journal")
        Text("Default order for your journal timeline.", style = RoamTheme.typography.body, color = RoamTheme.colors.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm)) {
            com.example.roam.core.domain.usecase.SearchSort.entries.forEach { option ->
                RoamTag(label = option.sortLabel(), selected = option == sort, onClick = { onSort(option) })
            }
        }
    }
}

@Composable
private fun StorageAndBackupSection(uiState: SettingsUiState, viewModel: SettingsViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.md)) {
        RoamSectionHeader("Storage and backup")
        val stats = uiState.storage
        if (stats != null) {
            Column(verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.xs)) {
                StatLine("Entries", stats.entries.toString())
                StatLine("Collections", stats.collections.toString())
                StatLine("Photographs", stats.attachments.toString())
                StatLine("Media storage", formatBytes(stats.mediaBytes))
            }
        }
        ExportSection(uiState.export, onExport = viewModel::exportJournal, onDismiss = viewModel::dismissExportStatus)
        ImportSection(uiState.import, viewModel)
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = RoamTheme.typography.body, color = RoamTheme.colors.textSecondary)
        Text(value, style = RoamTheme.typography.body, color = RoamTheme.colors.textPrimary)
    }
}

@Composable
private fun AboutSection(uiState: SettingsUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm)) {
        RoamSectionHeader("About")
        Text(uiState.appName, style = RoamTheme.typography.headline, color = RoamTheme.colors.textPrimary)
        Text(uiState.tagline, style = RoamTheme.typography.body, color = RoamTheme.colors.textSecondary)
        if (uiState.appVersion.isNotEmpty()) {
            Text("Version ${uiState.appVersion}", style = RoamTheme.typography.caption, color = RoamTheme.colors.textSecondary)
        }
    }
}

private fun com.example.roam.core.domain.preferences.ThemePreference.themeLabel() = when (this) {
    com.example.roam.core.domain.preferences.ThemePreference.System -> "System"
    com.example.roam.core.domain.preferences.ThemePreference.Light -> "Light"
    com.example.roam.core.domain.preferences.ThemePreference.Dark -> "Dark"
}

private fun com.example.roam.core.domain.usecase.SearchSort.sortLabel() = when (this) {
    com.example.roam.core.domain.usecase.SearchSort.Recent -> "Recently created"
    com.example.roam.core.domain.usecase.SearchSort.Oldest -> "Oldest first"
    com.example.roam.core.domain.usecase.SearchSort.Updated -> "Recently updated"
}

/** A compact human size, e.g. "2.4 MB". */
private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = listOf("KB", "MB", "GB")
    var value = bytes.toDouble() / 1024
    var unit = 0
    while (value >= 1024 && unit < units.lastIndex) { value /= 1024; unit++ }
    val rounded = (value * 10).toLong() / 10.0
    return "$rounded ${units[unit]}"
}

private fun ImportError.message(): String = when (this) {
    ImportError.NotAnArchive -> "That file isn't a ZIP archive. Choose the .zip file Roam exported."
    ImportError.MissingManifest, ImportError.MissingJournal -> "This archive isn't a Roam export. Choose the .zip file Roam exported."
    ImportError.UnknownFormat -> "This archive wasn't created by Roam."
    ImportError.UnsupportedVersion -> "This archive was made by a newer version of Roam. Please update to import it."
    ImportError.Malformed -> "This archive is damaged and couldn't be read. Try another copy of it."
    ImportError.UnsafePaths -> "This archive contains unsafe file paths and was rejected."
    ImportError.Unreadable -> "This archive couldn't be read. Try choosing it again."
}
