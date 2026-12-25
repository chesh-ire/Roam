package com.example.roam.feature.collections

import com.example.roam.core.common.LoadState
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
class CollectionsViewModelTest {
    private val journal = FakeJournal()
    private val dispatcher = StandardTestDispatcher()

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.open(): CollectionsViewModel {
        Dispatchers.setMain(dispatcher)
        val vm = CollectionsViewModel(journal.observeCollections, journal.collections, journal.fileStorage, journal.createCollection)
        backgroundScope.launch { vm.uiState.collect {} }
        return vm
    }

    private suspend fun CollectionsViewModel.cards() =
        (uiState.first { it.collections is LoadState.Ready }.collections as LoadState.Ready).value

    @Test
    fun `lists collections with their entry counts`() = runTest(dispatcher) {
        val vm = open()
        journal.createCollection("Lisbon").value()
        advanceUntilIdle()
        val trip = journal.collectionRows.value.values.single()
        journal.seedEntry("e1", collectionId = trip.id)
        journal.seedEntry("e2", collectionId = trip.id)

        val cards = vm.uiState.first { (it.collections as? LoadState.Ready)?.value?.firstOrNull()?.entryCount == 2 }
        assertEquals("Lisbon", (cards.collections as LoadState.Ready).value.single().name)
    }

    @Test
    fun `a blank name is rejected with a message`() = runTest(dispatcher) {
        val vm = open()
        var created: String? = null
        vm.create("   ", null) { created = it }
        advanceUntilIdle()
        assertEquals(null, created)
        assertEquals("A collection needs a name.", vm.uiState.value.nameError)
        assertTrue(journal.collectionRows.value.isEmpty())
    }

    @Test
    fun `creating a collection trims and reports the new id`() = runTest(dispatcher) {
        val vm = open()
        var created: String? = null
        vm.create("  Porto  ", "  By the river  ") { created = it }
        advanceUntilIdle()
        val stored = journal.collectionRows.value.values.single()
        assertEquals("Porto" to "By the river", stored.name to stored.description)
        assertEquals(stored.id, created)
    }
}
