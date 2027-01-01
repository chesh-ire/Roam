package com.example.roam.feature.search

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
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    private val fake = FakeSearch()
    private val dispatcher = StandardTestDispatcher()

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.open(): SearchViewModel {
        Dispatchers.setMain(dispatcher)
        val vm = fake.viewModel()
        backgroundScope.launch { vm.uiState.collect {} }
        return vm
    }

    private suspend fun SearchViewModel.results() =
        (uiState.first { it.results is LoadState.Ready && !it.isResting }.results as LoadState.Ready).value.map { it.id }

    @Test
    fun `resting state until a query or filter is active`() = runTest(dispatcher) {
        fake.put("a", "Tide")
        val vm = open()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isResting)
        assertTrue(vm.uiState.value.results.let { it is LoadState.Ready && it.value.isEmpty() })

        vm.onQueryChange("tide")
        advanceUntilIdle()
        assertEquals(listOf("a"), (vm.uiState.value.results as LoadState.Ready).value.map { it.id })
    }

    @Test
    fun `rapid typing debounces to a single search and keeps the newest results`() = runTest(dispatcher) {
        fake.put("tram", "Tram 28")
        fake.put("tide", "Low tide")
        val vm = open()
        advanceUntilIdle()

        vm.onQueryChange("tr")
        advanceTimeBy(100) // within the debounce window
        vm.onQueryChange("tram")
        advanceUntilIdle()

        assertEquals(listOf("tram"), vm.results())
        // Only the settled query was searched, not every intermediate keystroke.
        assertTrue(fake.searchedFor.none { it.query == "tr" })
    }

    @Test
    fun `a slow search does not overwrite a newer query`() = runTest(dispatcher) {
        fake.put("a", "alpha")
        fake.put("b", "beta")
        fake.searchDelayMillis = 1_000
        val vm = open()
        advanceUntilIdle()

        vm.onQueryChange("alpha")
        advanceTimeBy(300) // debounce elapsed, slow search in flight
        vm.onQueryChange("beta") // supersedes it
        advanceUntilIdle()
        assertEquals(listOf("b"), vm.results())
    }

    @Test
    fun `filters refresh results`() = runTest(dispatcher) {
        fake.put("a", "Tide")
        val vm = open()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isResting)

        vm.setPinnedOnly(true) // a filter alone activates search
        advanceUntilIdle()
        assertTrue(!vm.uiState.value.isResting)
        assertTrue(vm.uiState.value.criteria.pinnedOnly)

        vm.clearFilters()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isResting)
    }

    @Test
    fun `search history records on submit then dedupes and clears`() = runTest(dispatcher) {
        val vm = open()
        vm.onQueryChange("tide"); vm.onSubmit()
        vm.onQueryChange("harbour"); vm.onSubmit()
        vm.onQueryChange("tide"); vm.onSubmit()
        advanceUntilIdle()
        assertEquals(listOf("tide", "harbour"), vm.uiState.value.recents)

        vm.clearHistory()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.recents.isEmpty())
    }

    @Test
    fun `results update when entries change`() = runTest(dispatcher) {
        val vm = open()
        vm.onQueryChange("tide")
        advanceUntilIdle()
        assertTrue((vm.uiState.value.results as LoadState.Ready).value.isEmpty())

        fake.put("a", "Tide")
        advanceUntilIdle()
        assertEquals(listOf("a"), (vm.uiState.value.results as LoadState.Ready).value.map { it.id })
    }

    @Test
    fun `nothing found is never claimed before the search has run`() = runTest(dispatcher) {
        fake.put("a", "Tide")
        fake.searchDelayMillis = 500
        val vm = open()
        val states = mutableListOf<SearchUiState>()
        backgroundScope.launch { vm.uiState.collect { states += it } }
        advanceUntilIdle()

        vm.onQueryChange("tide")
        advanceUntilIdle()
        val claims = states.filter { !it.isResting && (it.results as? LoadState.Ready)?.value?.isEmpty() == true }
        assertEquals(emptyList(), claims)
    }
}
