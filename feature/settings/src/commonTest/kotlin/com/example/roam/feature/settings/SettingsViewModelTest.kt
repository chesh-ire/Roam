package com.example.roam.feature.settings

import com.example.roam.core.domain.export.ExportResult
import com.example.roam.core.domain.export.JournalExporter
import com.example.roam.core.domain.export.ImportConflictPolicy
import com.example.roam.core.domain.export.ImportError
import com.example.roam.core.domain.export.ImportInspection
import com.example.roam.core.domain.export.ImportPreview
import com.example.roam.core.domain.export.ImportResult
import com.example.roam.core.domain.export.JournalImporter
import com.example.roam.core.domain.usecase.ExportJournal
import com.example.roam.core.domain.usecase.ImportJournal
import com.example.roam.core.domain.usecase.InspectImport
import com.example.roam.platform.media.ArchivePicker
import com.example.roam.platform.filesystem.DocumentExporter
import com.example.roam.platform.filesystem.ExportOutcome
import com.example.roam.platform.filesystem.FileStorage
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    private var result = ExportResult("export/Roam.zip", entryCount = 2, mediaCount = 1, missingMedia = emptyList())
    private var exportThrows = false
    private var outcome = ExportOutcome.Shared

    private val exporter = object : JournalExporter {
        override suspend fun export(): ExportResult {
            if (exportThrows) throw RuntimeException("boom")
            return result
        }
    }
    private var sharedWith: String? = null
    private val documentExporter = object : DocumentExporter {
        override suspend fun share(absolutePath: String, suggestedName: String, mimeType: String): ExportOutcome {
            sharedWith = absolutePath
            return outcome
        }
    }
    private val deleted = mutableListOf<String>()
    private val fileStorage = object : FileStorage {
        override suspend fun write(relativePath: String, bytes: ByteArray) = Unit
        override suspend fun read(relativePath: String): ByteArray? = null
        override suspend fun exists(relativePath: String) = false
        override suspend fun delete(relativePath: String) = deleted.add(relativePath)
        override suspend fun importUnique(sourceUri: String, directory: String, extension: String) = ""
        override fun absolutePath(relativePath: String) = "/abs/$relativePath"
        override suspend fun directorySize(relativeDirectory: String) = 0L
    }

    // Import fakes
    private var pickerThrows = false
    var pickedArchive: String? = "/picked.zip"
    var inspection: ImportInspection = ImportInspection.Valid(
        ImportPreview(entryCount = 3, attachmentCount = 1, collectionCount = 1, tagCount = 2, exportedAt = 10, appVersion = "1.0", missingMedia = emptyList()),
    )
    var importResult = ImportResult(importedEntries = 3, skippedEntries = 0, importedCollections = 1, importedTags = 2, importedMedia = 1, missingMedia = 0)
    var importedWithPolicy: ImportConflictPolicy? = null

    private val picker = object : ArchivePicker {
        override suspend fun pickArchive(): String? = if (pickerThrows) throw RuntimeException("unreadable") else pickedArchive
    }
    private val importer = object : JournalImporter {
        override suspend fun inspect(archivePath: String) = inspection
        override suspend fun import(archivePath: String, policy: ImportConflictPolicy): ImportResult {
            importedWithPolicy = policy
            return importResult
        }
    }

    private val preferences = SettingsTestFakes.preferences()
    var entryCount = 7
    private val countRepo = SettingsTestFakes.entries { entryCount }
    private val collectionRepo = SettingsTestFakes.collections { 3 }
    private val attachmentRepo = SettingsTestFakes.attachments { 5 }

    private fun viewModel(): SettingsViewModel {
        Dispatchers.setMain(dispatcher)
        return SettingsViewModel(
            preferences, ExportJournal(exporter), InspectImport(importer), ImportJournal(importer),
            picker, documentExporter, fileStorage, countRepo, collectionRepo, attachmentRepo,
            com.example.roam.core.common.AppInfo("9.9"),
        )
    }

    @Test
    fun `importing shows a preview then restores under the chosen policy`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.chooseArchive()
        advanceUntilIdle()
        val preview = vm.uiState.value.import
        assertTrue(preview is ImportState.Preview && preview.preview.entryCount == 3)

        vm.setImportPolicy(ImportConflictPolicy.KeepExisting)
        vm.confirmImport()
        advanceUntilIdle()
        assertEquals(ImportConflictPolicy.KeepExisting, importedWithPolicy)
        assertEquals(ImportState.Done(importResult), vm.uiState.value.import)
    }

    @Test
    fun `an invalid archive is reported and nothing is imported`() = runTest(dispatcher) {
        inspection = ImportInspection.Invalid(ImportError.UnsupportedVersion)
        val vm = viewModel()
        vm.chooseArchive()
        advanceUntilIdle()
        assertEquals(ImportState.Invalid(ImportError.UnsupportedVersion), vm.uiState.value.import)
        assertEquals(null, importedWithPolicy)
    }

    @Test
    fun `cancelling the picker returns to idle`() = runTest(dispatcher) {
        pickedArchive = null
        val vm = viewModel()
        vm.chooseArchive()
        advanceUntilIdle()
        assertEquals(ImportState.Idle, vm.uiState.value.import)
    }

    @Test
    fun `an archive that cannot be opened is reported and not taken for a cancellation`() = runTest(dispatcher) {
        pickerThrows = true
        val vm = viewModel()
        vm.chooseArchive()
        advanceUntilIdle()
        assertEquals(ImportState.Failed, vm.uiState.value.import)
    }

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `storage stats and app version are reported`() = runTest(dispatcher) {
        entryCount = 12
        val vm = viewModel()
        advanceUntilIdle()
        val stats = vm.uiState.value.storage!!
        assertEquals(12, stats.entries)
        assertEquals(3, stats.collections)
        assertEquals(5, stats.attachments)
        assertEquals("9.9", vm.uiState.value.appVersion)
    }

    @Test
    fun `theme and sort selections update the preferences`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.setTheme(com.example.roam.core.domain.preferences.ThemePreference.Dark)
        vm.setJournalSort(com.example.roam.core.domain.usecase.SearchSort.Oldest)
        advanceUntilIdle()
        assertEquals(com.example.roam.core.domain.preferences.ThemePreference.Dark, vm.uiState.value.preferences.theme)
        assertEquals(com.example.roam.core.domain.usecase.SearchSort.Oldest, vm.uiState.value.preferences.journalSort)
    }

    @Test
    fun `export shares the archive and reports success`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.exportJournal()
        advanceUntilIdle()

        assertEquals("/abs/export/Roam.zip", sharedWith) // resolved to an absolute path for the saver
        assertTrue(deleted.isEmpty()) // the receiving app may still be reading it
        assertEquals(ExportState.Shared(result), vm.uiState.value.export)
    }

    @Test
    fun `an empty journal is reported without sharing`() = runTest(dispatcher) {
        result = result.copy(entryCount = 0)
        val vm = viewModel()
        vm.exportJournal()
        advanceUntilIdle()
        assertEquals(ExportState.Empty, vm.uiState.value.export)
        assertEquals(null, sharedWith)
    }

    @Test
    fun `a failed export is reported`() = runTest(dispatcher) {
        exportThrows = true
        val vm = viewModel()
        vm.exportJournal()
        advanceUntilIdle()
        assertEquals(ExportState.Failed, vm.uiState.value.export)
    }

    @Test
    fun `cancelling the share is reported`() = runTest(dispatcher) {
        outcome = ExportOutcome.Cancelled
        val vm = viewModel()
        vm.exportJournal()
        advanceUntilIdle()
        assertEquals(ExportState.Cancelled, vm.uiState.value.export)
        assertEquals(listOf("export/Roam.zip"), deleted) // nobody received this copy of the journal
    }

    @Test
    fun `missing media is surfaced in the success state`() = runTest(dispatcher) {
        result = result.copy(missingMedia = listOf("media/image-x.jpg"))
        val vm = viewModel()
        vm.exportJournal()
        advanceUntilIdle()
        val state = vm.uiState.value.export
        assertTrue(state is ExportState.Shared && state.result.missingMedia.size == 1)
    }
}
