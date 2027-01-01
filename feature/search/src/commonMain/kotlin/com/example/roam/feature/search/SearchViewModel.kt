package com.example.roam.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roam.core.common.LoadState
import com.example.roam.core.common.asLoadState
import com.example.roam.core.common.formatDate
import com.example.roam.core.domain.model.Collection
import com.example.roam.core.domain.model.EntryType
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.model.label
import com.example.roam.core.domain.repository.AttachmentRepository
import com.example.roam.core.domain.richtext.summaryText
import com.example.roam.core.domain.usecase.ClearSearchHistory
import com.example.roam.core.domain.usecase.ObserveCollections
import com.example.roam.core.domain.usecase.ObserveRecentSearches
import com.example.roam.core.domain.usecase.ObserveTags
import com.example.roam.core.domain.usecase.RecordSearch
import com.example.roam.core.domain.usecase.SearchCriteria
import com.example.roam.core.domain.usecase.SearchJournal
import com.example.roam.core.domain.usecase.SearchSort
import com.example.roam.platform.filesystem.FileStorage
import kotlin.coroutines.CoroutineContext
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class SearchViewModel(
    private val searchJournal: SearchJournal,
    observeRecentSearches: ObserveRecentSearches,
    observeCollections: ObserveCollections,
    observeTags: ObserveTags,
    private val recordSearch: RecordSearch,
    private val clearSearchHistory: ClearSearchHistory,
    private val attachments: AttachmentRepository,
    private val fileStorage: FileStorage,
    computation: CoroutineContext = Dispatchers.Default, // decoding entry text is not for the main thread
) : ViewModel() {
    private val criteria = MutableStateFlow(SearchCriteria())
    // The lists beside the results are conveniences: failing to read one must not end the search.
    private val collectionsFlow = observeCollections().catch { emit(emptyList()) }

    // A short debounce coalesces rapid typing; flatMapLatest cancels the previous search when the
    // criteria changes, so a slow query cannot overwrite a newer one with stale results.
    private val results = criteria
        .debounce { if (it.query.isBlank()) 0.milliseconds else DEBOUNCE }
        .distinctUntilChanged()
        .flatMapLatest { criteria ->
            if (!criteria.isActive) {
                flowOf(Found(criteria, LoadState.Ready(emptyList())))
            } else {
                combine(searchJournal(criteria), attachments.observeCovers(), collectionsFlow) { entries, covers, collections ->
                    val byId = collections.associateBy { it.id }
                    entries.map { it.toResult(covers, byId) }
                }.flowOn(computation).asLoadState().map { Found(criteria, it) }
            }
        }

    /** Results together with what was searched for, as they arrive some time after the criteria changes. */
    private class Found(val criteria: SearchCriteria, val results: LoadState<List<SearchResult>>) {
        /**
         * What to show while [current] may not have been searched for yet: the previous entries, so
         * that typing does not make the list flicker, but never that nothing was found.
         */
        fun resultsFor(current: SearchCriteria): LoadState<List<SearchResult>> = when {
            criteria == current -> results
            !current.isActive -> LoadState.Ready(emptyList())
            results is LoadState.Ready && results.value.isNotEmpty() -> results
            else -> LoadState.Loading
        }
    }

    val uiState: StateFlow<SearchUiState> = combine(
        criteria,
        results,
        observeRecentSearches().catch { emit(emptyList()) },
        collectionsFlow,
        observeTags().catch { emit(emptyList()) },
    ) { criteria, found, recents, collections, tags ->
        SearchUiState(criteria, found.resultsFor(criteria), recents, collections, tags)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    fun onQueryChange(query: String) = criteria.update { it.copy(query = query) }

    /** Remembers the current query. Called when the user submits from the keyboard or a recent. */
    fun onSubmit() {
        val query = criteria.value.query
        viewModelScope.launch { recordSearch(query) }
    }

    fun applyRecent(query: String) {
        criteria.update { it.copy(query = query) }
        onSubmit()
    }

    fun clearQuery() = criteria.update { it.copy(query = "") }

    fun toggleType(type: EntryType) = criteria.update {
        it.copy(types = if (type in it.types) it.types - type else it.types + type)
    }

    fun setCollection(collectionId: String?) = criteria.update { it.copy(collectionId = collectionId) }

    fun toggleTag(tagId: String) = criteria.update {
        it.copy(tagIds = if (tagId in it.tagIds) it.tagIds - tagId else it.tagIds + tagId)
    }

    fun setPinnedOnly(pinnedOnly: Boolean) = criteria.update { it.copy(pinnedOnly = pinnedOnly) }

    fun setDateRange(from: Long?, to: Long?) = criteria.update { it.copy(from = from, to = to) }

    fun setSort(sort: SearchSort) = criteria.update { it.copy(sort = sort) }

    /** Keeps the text query but drops every filter. */
    fun clearFilters() = criteria.update { SearchCriteria(query = it.query, sort = it.sort) }

    fun clearHistory() {
        viewModelScope.launch { clearSearchHistory() }
    }

    private fun MutableStateFlow<SearchCriteria>.update(block: (SearchCriteria) -> SearchCriteria) {
        value = block(value)
    }

    private fun JournalEntry.toResult(covers: Map<String, String>, collections: Map<String, Collection>): SearchResult {
        val summary = summaryText()
        val collectionName = collectionId?.let { collections[it]?.name }
        return SearchResult(
            id = id,
            title = summary.title ?: "Untitled",
            excerpt = summary.preview,
            meta = listOfNotNull(type.label, formatDate(createdAt), collectionName).joinToString(" · "),
            pinned = isPinned,
            coverPath = covers[id]?.let { fileStorage.absolutePath(it) },
        )
    }

    private companion object {
        val DEBOUNCE = 250.milliseconds
    }
}
