package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.model.EntryType

enum class SearchSort { Recent, Oldest, Updated }

/**
 * What to search for and how. Filters combine with AND; the selected [tagIds] match with OR (an
 * entry need carry only one of them). An empty [query] with no filters is [isActive] false, so the
 * screen shows its resting state rather than running a query.
 *
 * @property from earliest creation time to include (UTC epoch millis), inclusive, or null.
 * @property to latest creation time to include, inclusive, or null.
 */
data class SearchCriteria(
    val query: String = "",
    val types: Set<EntryType> = emptySet(),
    val collectionId: String? = null,
    val tagIds: Set<String> = emptySet(),
    val pinnedOnly: Boolean = false,
    val from: Long? = null,
    val to: Long? = null,
    val sort: SearchSort = SearchSort.Recent,
) {
    val hasFilters: Boolean
        get() = types.isNotEmpty() || collectionId != null || tagIds.isNotEmpty() ||
            pinnedOnly || from != null || to != null

    val isActive: Boolean
        get() = query.isNotBlank() || hasFilters
}
