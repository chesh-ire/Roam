package com.example.roam.feature.journal

import com.example.roam.core.common.LoadState
import com.example.roam.core.common.localDateOf
import com.example.roam.core.common.relativeDateLabel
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
class JournalTimelineTest {
    private val journal = FakeJournal()
    private val dispatcher = StandardTestDispatcher()
    private val day = 24L * 60 * 60 * 1000

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.open(): JournalViewModel {
        Dispatchers.setMain(dispatcher)
        val vm = JournalViewModel(journal.observeEntries, FakePreferences(), journal.clock, dispatcher)
        backgroundScope.launch { vm.uiState.collect {} }
        return vm
    }

    private suspend fun JournalViewModel.sections() = awaitSections { true }

    private suspend fun JournalViewModel.awaitSections(p: (List<TimelineSection>) -> Boolean): List<TimelineSection> =
        (uiState.first { it is LoadState.Ready && p(it.value) } as LoadState.Ready).value

    @Test
    fun `entries are grouped by local day newest day first`() = runTest(dispatcher) {
        journal.seed("today-late", createdAt = journal.now - 1_000)
        journal.seed("today-early", createdAt = journal.now - 2_000)
        journal.seed("yesterday", createdAt = journal.now - day)
        journal.seed("lastweek", createdAt = journal.now - 5 * day)

        val sections = open().sections()
        val today = localDateOf(journal.now)
        assertEquals(
            listOf("Today", "Yesterday", relativeDateLabel(localDateOf(journal.now - 5 * day), today)),
            sections.map { it.label },
        )
        assertEquals(listOf("today-late", "today-early"), sections.first().entries.map { it.title })
        assertEquals(1, sections[1].entries.size)
    }

    @Test
    fun `pinned entries lead their day and are marked`() = runTest(dispatcher) {
        journal.seed("plain", createdAt = journal.now - 1_000)
        journal.seed("pinned", createdAt = journal.now - 5_000, isPinned = true)
        val entries = open().sections().single().entries
        assertEquals(listOf("pinned", "plain"), entries.map { it.title })
        assertTrue(entries.first().pinned)
        assertTrue(!entries[1].pinned)
    }

    @Test
    fun `an old pinned entry does not move its day above newer ones`() = runTest(dispatcher) {
        journal.seed("today", createdAt = journal.now - 1_000)
        journal.seed("pinned", createdAt = journal.now - day, isPinned = true)
        assertEquals(listOf("Today", "Yesterday"), open().sections().map { it.label })
    }

    @Test
    fun `entry presentation shows the type and an untitled fallback`() = runTest(dispatcher) {
        journal.seed("e", title = null, text = "Low tide", type = EntryType.REFERENCE)
        val entry = open().sections().single().entries.single()
        assertEquals("Low tide", entry.title)
        assertEquals("Reference", entry.meta)

        journal.seed("blank", title = null, content = null, type = EntryType.FACT)
        assertEquals("Untitled", open().sections().flatMap { it.entries }.first { it.title == "Untitled" }.title)
    }

    @Test
    fun `empty journal yields no sections`() = runTest(dispatcher) {
        assertTrue(open().sections().isEmpty())
    }

    @Test
    fun `timeline refreshes when an entry is added and removed`() = runTest(dispatcher) {
        val vm = open()
        assertTrue(vm.sections().isEmpty())

        journal.seed("e", title = "Tide")
        assertEquals("Tide", vm.awaitSections { it.isNotEmpty() }.single().entries.single().title)

        journal.entryRepository.softDelete(journal.uuid("e"), journal.now)
        assertTrue(vm.awaitSections { it.isEmpty() }.isEmpty())
    }
}
