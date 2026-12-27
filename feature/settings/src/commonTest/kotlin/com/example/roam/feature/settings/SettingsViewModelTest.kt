package com.example.roam.feature.settings

import com.example.roam.core.domain.export.ExportResult
import com.example.roam.core.domain.export.JournalExporter
import com.example.roam.core.domain.usecase.ExportJournal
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
    private val fileStorage = object : FileStorage {
        override suspend fun write(relativePath: String, bytes: ByteArray) = Unit
        override suspend fun read(relativePath: String): ByteArray? = null
        override suspend fun exists(relativePath: String) = false
        override suspend fun delete(relativePath: String) = false
        override suspend fun importUnique(sourceUri: String, directory: String, extension: String) = ""
        override fun absolutePath(relativePath: String) = "/abs/$relativePath"
    }

    private fun viewModel(): SettingsViewModel {
        Dispatchers.setMain(dispatcher)
        return SettingsViewModel(ExportJournal(exporter), documentExporter, fileStorage)
    }

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `export shares the archive and reports success`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.exportJournal()
        assertEquals(ExportState.Working, vm.uiState.value.export)
        advanceUntilIdle()

        assertEquals("/abs/export/Roam.zip", sharedWith) // resolved to an absolute path for the saver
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
