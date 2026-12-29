package com.example.roam.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roam.core.domain.export.ExportResult
import com.example.roam.core.domain.export.ImportConflictPolicy
import com.example.roam.core.domain.export.ImportInspection
import com.example.roam.core.domain.export.ImportPreview
import com.example.roam.core.domain.export.ImportResult
import com.example.roam.core.domain.usecase.ExportJournal
import com.example.roam.core.domain.usecase.ImportJournal
import com.example.roam.core.domain.usecase.InspectImport
import com.example.roam.platform.filesystem.DocumentExporter
import com.example.roam.platform.filesystem.ExportOutcome
import com.example.roam.platform.filesystem.FileStorage
import com.example.roam.platform.media.ArchivePicker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the export action is currently doing. */
sealed interface ExportState {
    data object Idle : ExportState
    data object Working : ExportState
    data class Shared(val result: ExportResult) : ExportState
    data object Empty : ExportState
    data object Cancelled : ExportState
    data object Failed : ExportState
}

/** The steps of importing: pick → validate → preview+policy → restore → summary. */
sealed interface ImportState {
    data object Idle : ImportState

    /** Picking a file or validating the chosen archive. */
    data object Preparing : ImportState

    /** The archive is valid; the user reviews it and chooses a policy. */
    data class Preview(val preview: ImportPreview, val archivePath: String, val policy: ImportConflictPolicy) : ImportState

    /** Restoring the journal. */
    data object Restoring : ImportState

    data class Done(val result: ImportResult) : ImportState
    data class Invalid(val error: com.example.roam.core.domain.export.ImportError) : ImportState
    data object Failed : ImportState
}

data class SettingsUiState(
    val export: ExportState = ExportState.Idle,
    val import: ImportState = ImportState.Idle,
)

private const val ARCHIVE_NAME = "Roam-Export.zip"
private const val ZIP_MIME = "application/zip"

class SettingsViewModel(
    private val exportJournal: ExportJournal,
    private val inspectImport: InspectImport,
    private val importJournal: ImportJournal,
    private val archivePicker: ArchivePicker,
    private val documentExporter: DocumentExporter,
    private val fileStorage: FileStorage,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    // --- Export ---

    fun exportJournal() {
        if (_uiState.value.export == ExportState.Working) return
        setExport(ExportState.Working)
        viewModelScope.launch {
            val result = runCatchingOrNull { exportJournal.invoke() } ?: run { setExport(ExportState.Failed); return@launch }
            if (result.isEmpty) {
                setExport(ExportState.Empty)
                return@launch
            }
            val outcome = runCatchingOrNull {
                documentExporter.share(fileStorage.absolutePath(result.archiveRelativePath), ARCHIVE_NAME, ZIP_MIME)
            } ?: run { setExport(ExportState.Failed); return@launch }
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

    // --- Import ---

    /** Picks an archive and validates it, landing on a preview or an error. */
    fun chooseArchive() {
        if (_uiState.value.import == ImportState.Preparing || _uiState.value.import == ImportState.Restoring) return
        setImport(ImportState.Preparing)
        viewModelScope.launch {
            val path = runCatchingOrNull { archivePicker.pickArchive() }
            if (path == null) {
                setImport(ImportState.Idle) // cancelled or unavailable
                return@launch
            }
            when (val inspection = runCatchingOrNull { inspectImport(path) }) {
                null -> setImport(ImportState.Failed)
                is ImportInspection.Invalid -> setImport(ImportState.Invalid(inspection.error))
                is ImportInspection.Valid ->
                    setImport(ImportState.Preview(inspection.preview, path, ImportConflictPolicy.ImportAsNew))
            }
        }
    }

    fun setImportPolicy(policy: ImportConflictPolicy) {
        val preview = _uiState.value.import as? ImportState.Preview ?: return
        setImport(preview.copy(policy = policy))
    }

    fun confirmImport() {
        val preview = _uiState.value.import as? ImportState.Preview ?: return
        setImport(ImportState.Restoring)
        viewModelScope.launch {
            val result = runCatchingOrNull { importJournal(preview.archivePath, preview.policy) }
            setImport(if (result == null) ImportState.Failed else ImportState.Done(result))
        }
    }

    fun dismissImport() = setImport(ImportState.Idle)

    private suspend fun <T> runCatchingOrNull(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private fun setExport(state: ExportState) = _uiState.update { it.copy(export = state) }
    private fun setImport(state: ImportState) = _uiState.update { it.copy(import = state) }
}
