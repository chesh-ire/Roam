package com.example.roam.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roam.core.domain.export.ExportResult
import com.example.roam.core.domain.usecase.ExportJournal
import com.example.roam.platform.filesystem.DocumentExporter
import com.example.roam.platform.filesystem.ExportOutcome
import com.example.roam.platform.filesystem.FileStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the export action is currently doing. */
sealed interface ExportState {
    data object Idle : ExportState

    /** Building the archive. */
    data object Working : ExportState

    /** The archive was handed to the platform's save/share UI. */
    data class Shared(val result: ExportResult) : ExportState

    /** The journal has no entries to export. */
    data object Empty : ExportState

    data object Cancelled : ExportState
    data object Failed : ExportState
}

data class SettingsUiState(val export: ExportState = ExportState.Idle)

private const val ARCHIVE_NAME = "Roam-Export.zip"
private const val ZIP_MIME = "application/zip"

class SettingsViewModel(
    private val exportJournal: ExportJournal,
    private val documentExporter: DocumentExporter,
    private val fileStorage: FileStorage,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun exportJournal() {
        if (_uiState.value.export == ExportState.Working) return
        setExport(ExportState.Working)
        viewModelScope.launch {
            val result = try {
                exportJournal.invoke()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                setExport(ExportState.Failed)
                return@launch
            }
            if (result.isEmpty) {
                setExport(ExportState.Empty)
                return@launch
            }
            val outcome = try {
                documentExporter.share(fileStorage.absolutePath(result.archiveRelativePath), ARCHIVE_NAME, ZIP_MIME)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                setExport(ExportState.Failed)
                return@launch
            }
            setExport(
                when (outcome) {
                    ExportOutcome.Shared -> ExportState.Shared(result)
                    ExportOutcome.Cancelled -> ExportState.Cancelled
                    ExportOutcome.Unavailable -> ExportState.Failed
                },
            )
        }
    }

    fun dismissExportStatus() = setExport(ExportState.Idle)

    private fun setExport(state: ExportState) = _uiState.update { it.copy(export = state) }
}
