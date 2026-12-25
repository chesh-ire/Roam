package com.example.roam.feature.journal.detail

import com.example.roam.core.common.LoadState
import com.example.roam.feature.journal.FakeJournal
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class EntryDetailViewModelTest {
    private val journal = FakeJournal()
    private val dispatcher = StandardTestDispatcher()

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(entryId: String): EntryDetailViewModel {
        Dispatchers.setMain(dispatcher)
        return EntryDetailViewModel(
            entryId, journal.entryRepository, journal.collectionRepository,
            com.example.roam.feature.journal.attachment.FakeAttachmentRepository(),
            journal.tagRepository,
            com.example.roam.feature.journal.attachment.FakeFileStorage(),
            journal.observeCollectionsUseCase,
            journal.updateEntry, journal.deleteEntry, journal.assignEntryToCollection,
        )
    }

    private fun TestScope.open(entryId: String): EntryDetailViewModel {
        val vm = viewModel(entryId)
        backgroundScope.launch { vm.uiState.collect {} }
        return vm
    }

    private suspend fun EntryDetailViewModel.ready() = uiState.first { it.entry is LoadState.Ready }

    @Test
    fun `shows the entry with its collection`() = runTest(dispatcher) {
        journal.collectionRepository.create(com.example.roam.core.domain.model.Collection("c", "Lisbon", null, null, 1, 1))
        journal.seed("e", title = "Tide", text = "Low tide", collectionId = "c")
        val vm = open(journal.uuid("e"))
        val detail = (vm.ready().entry as LoadState.Ready).value!!
        assertEquals("Tide", detail.title)
        assertEquals("Lisbon", detail.collectionName)
        assertTrue(!detail.isPinned)
    }

    @Test
    fun `pinning toggles and reports failure`() = runTest(dispatcher) {
        journal.seed("e", title = "Tide")
        val vm = open(journal.uuid("e"))
        vm.ready()
        vm.togglePin()
        advanceUntilIdle()
        assertTrue(journal.live().getValue(journal.uuid("e")).isPinned)

        journal.failWrites = true
        vm.togglePin()
        advanceUntilIdle()
        assertEquals(ActionError.Pin, vm.uiState.value.error)
        assertTrue(journal.live().getValue(journal.uuid("e")).isPinned) // unchanged
    }

    @Test
    fun `delete soft-deletes and signals navigation`() = runTest(dispatcher) {
        journal.seed("e", title = "Tide")
        val vm = open(journal.uuid("e"))
        vm.ready()
        vm.delete()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isDeleted)
        assertTrue(journal.live().isEmpty())
        assertNull(journal.entryRepository.getById(journal.uuid("e")))
    }

    @Test
    fun `a missing entry is reported as absent`() = runTest(dispatcher) {
        val vm = open("missing")
        assertNull((vm.ready().entry as LoadState.Ready).value)
    }

    @Test
    fun `a delete failure is reported and does not navigate`() = runTest(dispatcher) {
        journal.seed("e", title = "Tide")
        val vm = open(journal.uuid("e"))
        vm.ready()
        journal.failWrites = true
        vm.delete()
        advanceUntilIdle()
        assertEquals(ActionError.Delete, vm.uiState.value.error)
        assertTrue(!vm.uiState.value.isDeleted)
    }
}
