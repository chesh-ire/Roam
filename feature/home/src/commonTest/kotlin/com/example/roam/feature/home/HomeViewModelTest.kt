package com.example.roam.feature.home

import com.example.roam.core.common.LoadState
import com.example.roam.core.common.editorialDate
import com.example.roam.core.common.localDateOf
import com.example.roam.core.domain.model.EntryType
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
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val journal = FakeEntries()
    private val dispatcher = StandardTestDispatcher()

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.open(): HomeViewModel {
        Dispatchers.setMain(dispatcher)
        val vm = HomeViewModel(journal.observeEntries, journal.coverRepository, journal.fileStorage, journal.clock, dispatcher)
        backgroundScope.launch { vm.uiState.collect {} }
        return vm
    }

    private suspend fun HomeViewModel.feed() = awaitFeed { true }

    private suspend fun HomeViewModel.awaitFeed(p: (HomeFeed) -> Boolean): HomeFeed =
        (uiState.first { (it.feed as? LoadState.Ready)?.value?.let(p) == true }.feed as LoadState.Ready).value

    @Test
    fun `recent lists newest first and excludes pinned`() = runTest(dispatcher) {
        journal.put("old", createdAt = journal.now - 2_000)
        journal.put("new", createdAt = journal.now)
        journal.put("mid", createdAt = journal.now - 1_000)
        journal.put("pin", createdAt = journal.now - 500, isPinned = true)

        val feed = open().feed()
        assertEquals(listOf("pin"), feed.pinned.map { it.id })
        assertEquals(listOf("new", "mid", "old"), feed.recent.map { it.id })
        assertTrue(feed.recent.none { it.pinned })
    }

    @Test
    fun `recent is capped so the whole timeline is not duplicated`() = runTest(dispatcher) {
        repeat(8) { journal.put("e$it", createdAt = journal.now - it) }
        assertEquals(5, open().feed().recent.size)
    }

    @Test
    fun `empty journal yields an empty feed and a date heading`() = runTest(dispatcher) {
        val vm = open()
        val state = vm.uiState.first { it.feed is LoadState.Ready }
        assertTrue((state.feed as LoadState.Ready).value.isEmpty)
        assertEquals(editorialDate(localDateOf(journal.now)), state.dateLine)
    }

    @Test
    fun `entry presentation carries type and date and an untitled fallback`() = runTest(dispatcher) {
        journal.put("e", title = null, text = "A loose thought", type = EntryType.FACT)
        val entry = open().feed().recent.single()
        assertEquals("A loose thought", entry.title) // borrows the first line
        assertTrue(entry.meta.startsWith("Fact · "))

        journal.put("blank", title = null, text = null, type = EntryType.THOUGHT)
        assertEquals("Untitled", open().feed().recent.first { it.id == "blank" }.title)
    }

    @Test
    fun `feed refreshes when entries change`() = runTest(dispatcher) {
        val vm = open()
        assertTrue(vm.awaitFeed { it.isEmpty }.isEmpty)

        journal.put("e", title = "Tide")
        assertEquals(listOf("e"), vm.awaitFeed { it.recent.isNotEmpty() }.recent.map { it.id })

        journal.put("e", title = "Tide", isPinned = true)
        assertEquals(listOf("e"), vm.awaitFeed { it.pinned.isNotEmpty() }.pinned.map { it.id })

        journal.remove("e")
        assertTrue(vm.awaitFeed { it.isEmpty }.isEmpty)
    }
}
