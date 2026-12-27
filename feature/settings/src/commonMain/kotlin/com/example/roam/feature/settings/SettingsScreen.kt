package com.example.roam.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.roam.core.designsystem.component.RoamButton
import com.example.roam.core.designsystem.component.RoamSectionHeader
import com.example.roam.core.designsystem.component.RoamSurface
import com.example.roam.core.designsystem.theme.RoamTheme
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
        }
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
        is ExportState.Shared -> {
            val result = state.result
            buildString {
                append("Ready to save: ${result.entryCount} ")
                append(if (result.entryCount == 1) "entry" else "entries")
                if (result.mediaCount > 0) append(" and ${result.mediaCount} photos")
                append(".")
                if (result.missingMedia.isNotEmpty()) {
                    append(" ${result.missingMedia.size} photo(s) were missing and were left out.")
                }
            }
        }
        ExportState.Empty -> "There are no entries to export yet."
        ExportState.Cancelled -> "Export cancelled."
        ExportState.Failed -> "The export couldn't be completed. Please try again."
    }
    val isProblem = state == ExportState.Failed
    RoamSurface(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm)) {
            Text(
                text = message,
                style = RoamTheme.typography.body,
                color = if (isProblem) RoamTheme.colors.error else RoamTheme.colors.textPrimary,
            )
            RoamButton("Dismiss", onClick = onDismiss, style = com.example.roam.core.designsystem.component.RoamButtonStyle.Quiet)
        }
    }
}
