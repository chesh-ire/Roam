package com.example.roam.feature.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roam.core.common.LoadState
import com.example.roam.core.common.asLoadState
import com.example.roam.core.common.localDateOf
import com.example.roam.core.common.relativeDateLabel
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.model.label
import com.example.roam.core.domain.preferences.PreferencesRepository
import com.example.roam.core.domain.richtext.summaryText
import com.example.roam.core.domain.usecase.ObserveEntries
import com.example.roam.core.domain.usecase.SearchSort
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** A day's worth of entries under one heading, e.g. "Today" or "14 March 2026". */
data class TimelineSection(
    val key: String,
    val label: String,
    val entries: List<EntrySummary>,
)

/** One entry in the timeline. [meta] is the type; the date is the section heading. */
data class EntrySummary(
    val id: String,
    val title: String,
    val excerpt: String?,
    val meta: String,
    val pinned: Boolean,
)

/**
 * The journal as a chronological archive: entries newest first, grouped by their local calendar
 * date. [ObserveEntries] keeps it live, so creating, editing, pinning or deleting refreshes it.
 *
 * @param computation where the timeline is built. Decoding the text of every entry takes long enough
 * in a big journal to drop frames on the main thread.
 */
class JournalViewModel(
    observeEntries: ObserveEntries,
    preferences: PreferencesRepository,
    private val clock: Clock = Clock.System,
    computation: CoroutineContext = Dispatchers.Default,
) : ViewModel() {
    val uiState: StateFlow<LoadState<List<TimelineSection>>> =
        combine(observeEntries(), preferences.preferences) { entries, prefs -> toTimeline(entries, prefs.journalSort) }
            .flowOn(computation)
            .asLoadState()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoadState.Loading)

    private fun toTimeline(entries: List<JournalEntry>, sort: SearchSort): List<TimelineSection> {
        val today = localDateOf(clock.now().toEpochMilliseconds())
        // Days follow the user's default order. Pinned entries lead within their day only: an old
        // pinned entry must not pull its whole day above today.
        return entries.sortedWith { a, b -> sort.compare(a, b) }
            .groupBy { localDateOf(it.createdAt) }
            .map { (date, dayEntries) ->
                TimelineSection(
                    key = date.toString(),
                    label = relativeDateLabel(date, today),
                    entries = dayEntries.sortedByDescending { it.isPinned }.map { it.toSummary() },
                )
            }
    }

    // Order days and entries by the chosen sort; the day grouping follows the leading entry's order.
    private fun SearchSort.compare(a: JournalEntry, b: JournalEntry): Int = when (this) {
        SearchSort.Recent -> b.createdAt.compareTo(a.createdAt)
        SearchSort.Oldest -> a.createdAt.compareTo(b.createdAt)
        SearchSort.Updated -> b.updatedAt.compareTo(a.updatedAt)
    }
}

internal fun JournalEntry.toSummary(): EntrySummary {
    val summary = summaryText()
    return EntrySummary(
        id = id,
        title = summary.title ?: "Untitled",
        excerpt = summary.preview,
        meta = type.label,
        pinned = isPinned,
    )
}

/** The entry's type, date and pin status on one line, for the detail header. */
internal fun JournalEntry.caption(): String =
    listOfNotNull(type.label, com.example.roam.core.common.formatDate(createdAt), "Pinned".takeIf { isPinned })
        .joinToString(" · ")
