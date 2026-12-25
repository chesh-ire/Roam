package com.example.roam.feature.home

import com.example.roam.core.common.LoadState

/**
 * @property dateLine an editorial date heading under the wordmark, e.g. "Thursday, 25 December".
 * @property feed pinned and recent entries, or the loading/failed state while they arrive.
 */
data class HomeUiState(
    val wordmark: String = "Roam",
    val tagline: String = "A field journal for the curious.",
    val dateLine: String? = null,
    val feed: LoadState<HomeFeed> = LoadState.Loading,
)

data class HomeFeed(
    val pinned: List<HomeEntry>,
    val recent: List<HomeEntry>,
) {
    val isEmpty: Boolean get() = pinned.isEmpty() && recent.isEmpty()
}

/** One entry as shown on Home. [meta] is already formatted (type and date). */
data class HomeEntry(
    val id: String,
    val title: String,
    val preview: String?,
    val meta: String,
    val pinned: Boolean,
    /** Absolute path of the entry's first photo, for a feed thumbnail, or null. */
    val imagePath: String? = null,
)
