package com.example.roam.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roam.core.common.asLoadState
import com.example.roam.core.common.editorialDate
import com.example.roam.core.common.formatDate
import com.example.roam.core.common.localDateOf
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.model.label
import com.example.roam.core.domain.repository.AttachmentRepository
import com.example.roam.core.domain.richtext.summaryText
import com.example.roam.core.domain.usecase.ObserveEntries
import com.example.roam.platform.filesystem.FileStorage
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Home shows the pinned entries and the few most recent unpinned ones. Pinned entries are left out
 * of Recent so the same entry is not listed twice. Entries arrive from [ObserveEntries] already
 * ordered pinned-first then newest-first, so the screen refreshes itself on any change.
 */
class HomeViewModel(
    observeEntries: ObserveEntries,
    attachments: AttachmentRepository,
    private val fileStorage: FileStorage,
    private val clock: Clock = Clock.System,
    computation: CoroutineContext = Dispatchers.Default, // decoding entry text is not for the main thread
) : ViewModel() {
    val uiState: StateFlow<HomeUiState> = combine(observeEntries(), attachments.observeCovers(), ::toFeed)
        .flowOn(computation)
        .asLoadState()
        .map { feed -> HomeUiState(dateLine = editorialDate(localDateOf(clock.now().toEpochMilliseconds())), feed = feed) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private fun toFeed(entries: List<JournalEntry>, covers: Map<String, String>) = HomeFeed(
        pinned = entries.filter { it.isPinned }.map { it.toHomeEntry(covers) },
        recent = entries.filterNot { it.isPinned }.take(RECENT_COUNT).map { it.toHomeEntry(covers) },
    )

    private fun JournalEntry.toHomeEntry(covers: Map<String, String>): HomeEntry {
        val summary = summaryText()
        return HomeEntry(
            id = id,
            title = summary.title ?: "Untitled",
            preview = summary.preview,
            meta = "${type.label} · ${formatDate(createdAt)}",
            pinned = isPinned,
            imagePath = covers[id]?.let { fileStorage.absolutePath(it) },
        )
    }

    private companion object {
        const val RECENT_COUNT = 5
    }
}
