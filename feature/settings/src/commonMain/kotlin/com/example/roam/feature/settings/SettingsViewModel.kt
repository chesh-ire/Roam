package com.example.roam.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roam.core.domain.export.ExportResult
import com.example.roam.core.domain.export.ImportConflictPolicy
import com.example.roam.core.domain.export.ImportInspection
import com.example.roam.core.domain.export.ImportPreview
import com.example.roam.core.domain.export.ImportResult
import com.example.roam.core.common.AppInfo
import com.example.roam.core.domain.preferences.AppPreferences
import com.example.roam.core.domain.preferences.PreferencesRepository
import com.example.roam.core.domain.preferences.ThemePreference
import com.example.roam.core.domain.repository.AttachmentRepository
import com.example.roam.core.domain.repository.CollectionRepository
import com.example.roam.core.domain.repository.JournalEntryRepository
import com.example.roam.core.domain.usecase.ExportJournal
import com.example.roam.core.domain.usecase.SearchSort
import com.example.roam.core.domain.usecase.ImportJournal
import com.example.roam.core.domain.usecase.InspectImport
import com.example.roam.platform.filesystem.DocumentExporter
import com.example.roam.platform.filesystem.ExportOutcome
import com.example.roam.platform.filesystem.FileStorage
import com.example.roam.platform.media.ArchivePicker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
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

/** Local-data figures shown in Settings. [mediaBytes] is the size of Roam's stored photographs. */
data class StorageStats(
    val entries: Int,
    val collections: Int,
    val attachments: Int,
    val mediaBytes: Long,
)

data class SettingsUiState(
    val preferences: AppPreferences = AppPreferences(),
    val storage: StorageStats? = null,
    val appName: String = "Roam",
    val tagline: String = "A field journal for the curious.",
    val appVersion: String = "",
    val export: ExportState = ExportState.Idle,
    val import: ImportState = ImportState.Idle,
)

private const val ARCHIVE_NAME = "Roam-Export.zip"
private const val ZIP_MIME = "application/zip"

class SettingsViewModel(
    private val preferences: PreferencesRepository,
    private val exportJournal: ExportJournal,
    private val inspectImport: InspectImport,
    private val importJournal: ImportJournal,
    private val archivePicker: ArchivePicker,
    private val documentExporter: DocumentExporter,
    private val fileStorage: FileStorage,
    private val entries: JournalEntryRepository,
    private val collections: CollectionRepository,
    private val attachments: AttachmentRepository,
    appInfo: AppInfo,
) : ViewModel() {
    private val transient = MutableStateFlow(TransientState())
    private val storage = MutableStateFlow<StorageStats?>(null)

    private data class TransientState(
        val appVersion: String = "",
        val export: ExportState = ExportState.Idle,
        val import: ImportState = ImportState.Idle,
    )

    val uiState: StateFlow<SettingsUiState> =
        combine(preferences.preferences, storage, transient) { prefs, stats, transient ->
            SettingsUiState(
                preferences = prefs, storage = stats, appVersion = transient.appVersion,
                export = transient.export, import = transient.import,
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, SettingsUiState())

    init {
        transient.update { it.copy(appVersion = appInfo.version) }
        refreshStorage()
    }

    fun setTheme(theme: ThemePreference) = preferences.setTheme(theme)

    fun setJournalSort(sort: SearchSort) = preferences.setJournalSort(sort)

    private fun refreshStorage() {
        viewModelScope.launch {
            val stats = runCatchingOrNull {
                StorageStats(
                    entries = entries.count(),
                    collections = collections.count(),
                    attachments = attachments.count(),
                    mediaBytes = fileStorage.directorySize("media"),
                )
            }
            storage.value = stats
        }
    }

    // --- Export ---

    fun exportJournal() {
        if (transient.value.export == ExportState.Working) return
        setExport(ExportState.Working)
        viewModelScope.launch {
            val result = runCatchingOrNull { exportJournal.invoke() } ?: run { setExport(ExportState.Failed); return@launch }
            if (result.isEmpty) {
                discard(result)
                setExport(ExportState.Empty)
                return@launch
            }
            val outcome = runCatchingOrNull {
                documentExporter.share(fileStorage.absolutePath(result.archiveRelativePath), ARCHIVE_NAME, ZIP_MIME)
            } ?: ExportOutcome.Unavailable
            // Once shared, the receiving app may still be reading it; the next export clears it.
            if (outcome != ExportOutcome.Shared) discard(result)
            setExport(
                when (outcome) {
                    ExportOutcome.Shared -> ExportState.Shared(result)
                    ExportOutcome.Cancelled -> ExportState.Cancelled
                    ExportOutcome.Unavailable -> ExportState.Failed
                },
            )
        }
    }

    /** Deletes an archive nobody received: it is a second copy of the whole journal. */
    private suspend fun discard(result: ExportResult) {
        runCatchingOrNull { fileStorage.delete(result.archiveRelativePath) }
    }

    fun dismissExportStatus() = setExport(ExportState.Idle)

    // --- Import ---

    /** Picks an archive and validates it, landing on a preview or an error. */
    fun chooseArchive() {
        if (transient.value.import == ImportState.Preparing || transient.value.import == ImportState.Restoring) return
        setImport(ImportState.Preparing)
        viewModelScope.launch {
            val path = try {
                archivePicker.pickArchive()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                setImport(ImportState.Failed) // the picker could not open, or the file not be copied
                return@launch
            }
            if (path == null) {
                setImport(ImportState.Idle) // cancelled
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
        val preview = transient.value.import as? ImportState.Preview ?: return
        setImport(preview.copy(policy = policy))
    }

    fun confirmImport() {
        val preview = transient.value.import as? ImportState.Preview ?: return
        setImport(ImportState.Restoring)
        viewModelScope.launch {
            val result = runCatchingOrNull { importJournal(preview.archivePath, preview.policy) }
            setImport(if (result == null) ImportState.Failed else ImportState.Done(result))
            if (result != null) refreshStorage()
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

    private fun setExport(state: ExportState) = transient.update { it.copy(export = state) }
    private fun setImport(state: ImportState) = transient.update { it.copy(import = state) }
}
