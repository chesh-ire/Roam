package com.example.roam.feature.search

import com.example.roam.core.common.LoadState
import com.example.roam.core.domain.model.Collection
import com.example.roam.core.domain.model.Tag
import com.example.roam.core.domain.usecase.SearchCriteria

/** One search result, mapped for the reusable entry item. */
data class SearchResult(
    val id: String,
    val title: String,
    val excerpt: String?,
    val meta: String,
    val pinned: Boolean,
    val coverPath: String?,
)

/**
 * @property results Ready(empty) with [isResting] true is the initial/recents state; Ready(empty)
 * with an active query is "no results".
 */
data class SearchUiState(
    val criteria: SearchCriteria = SearchCriteria(),
    val results: LoadState<List<SearchResult>> = LoadState.Ready(emptyList()),
    val recents: List<String> = emptyList(),
    val collections: List<Collection> = emptyList(),
    val tags: List<Tag> = emptyList(),
) {
    val query: String get() = criteria.query
    val isResting: Boolean get() = !criteria.isActive
}
