package com.example.roam.feature.collections

import com.example.roam.core.common.LoadState
import com.example.roam.feature.collections.detail.CollectionDetailViewModel
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class CollectionDetailViewModelTest {
    private val journal = FakeJournal()
    private val dispatcher = StandardTestDispatcher()

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.open(id: String): CollectionDetailViewModel {
        Dispatchers.setMain(dispatcher)
        val vm = CollectionDetailViewModel(
            id, journal.collections, journal.entries, journal.attachments, journal.fileStorage,
            journal.updateCollection, journal.deleteCollection, journal.assign, dispatcher,
        )
        backgroundScope.launch { vm.uiState.collect {} }
        return vm
    }

    private suspend fun collectionId(): String {
        journal.createCollection("Lisbon").value()
        return journal.collectionRows.value.values.single().id
    }

    @Test
    fun `shows the collection and its entries reactively`() = runTest(dispatcher) {
        val id = collectionId()
        journal.seedEntry("in", collectionId = id)
        journal.seedEntry("out")
        val vm = open(id)
        val ready = vm.uiState.first { (it.collection as? LoadState.Ready)?.value != null }
        assertEquals("Lisbon", (ready.collection as LoadState.Ready).value!!.name)
        assertEquals(listOf("in"), vm.uiState.first { it.entries.isNotEmpty() }.entries.map { it.id })
    }

    @Test
    fun `adding and removing entries updates membership`() = runTest(dispatcher) {
        val id = collectionId()
        journal.seedEntry("e1")
        val vm = open(id)
        advanceUntilIdle()

        vm.addEntry("e1")
        advanceUntilIdle()
        assertEquals(id, journal.entryRows.value.getValue("e1").collectionId)
        assertEquals(listOf("e1"), vm.uiState.first { it.entries.isNotEmpty() }.entries.map { it.id })

        vm.removeEntry("e1")
        advanceUntilIdle()
        assertEquals(null, journal.entryRows.value.getValue("e1").collectionId)
        assertTrue(vm.uiState.first { it.entries.isEmpty() }.entries.isEmpty())
    }

    @Test
    fun `editing validates the name`() = runTest(dispatcher) {
        val id = collectionId()
        val vm = open(id)
        advanceUntilIdle()
        vm.edit("  ", null)
        advanceUntilIdle()
        assertEquals("A collection needs a name.", vm.uiState.value.nameError)
        vm.edit("Porto", "Riverside")
        advanceUntilIdle()
        assertEquals("Porto", journal.collectionRows.value.getValue(id).name)
    }

    @Test
    fun `the edit dialog closes only once the change is saved`() = runTest(dispatcher) {
        val vm = open(collectionId())
        advanceUntilIdle()
        var saved = 0
        vm.edit("  ", null) { saved++ }
        advanceUntilIdle()
        assertEquals(0, saved)

        vm.clearNameError()
        advanceUntilIdle()
        assertEquals(null, vm.uiState.value.nameError) // not shown again when the dialog reopens
        vm.edit("Porto", null) { saved++ }
        advanceUntilIdle()
        assertEquals(1, saved)
    }

    @Test
    fun `a failed deletion is reported and the collection stays`() = runTest(dispatcher) {
        val id = collectionId()
        val vm = open(id)
        advanceUntilIdle()
        journal.failWrites = true
        vm.delete()
        advanceUntilIdle()
        assertTrue(!vm.uiState.value.isDeleted)
        assertEquals("The collection couldn't be deleted. Try again.", vm.uiState.value.error)
        assertTrue(id in journal.collectionRows.value)
    }

    @Test
    fun `deleting keeps entries but unassigns them`() = runTest(dispatcher) {
        val id = collectionId()
        journal.seedEntry("e1", collectionId = id)
        val vm = open(id)
        advanceUntilIdle()
        vm.delete()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isDeleted)
        assertEquals(null, journal.collectionRows.value[id])
        assertEquals(null, journal.entryRows.value.getValue("e1").collectionId) // kept, unassigned
    }
}
