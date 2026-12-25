package com.example.roam.feature.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roam.core.common.LoadState
import com.example.roam.core.common.asLoadState
import com.example.roam.core.common.formatDate
import com.example.roam.core.domain.model.EntryType
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.richtext.plainText
import com.example.roam.core.domain.usecase.ObserveEntries
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class EntrySummary(
    val id: String,
    val title: String,
    val excerpt: String?,
    val caption: String,
)

class JournalViewModel(observeEntries: ObserveEntries) : ViewModel() {
    val uiState: StateFlow<LoadState<List<EntrySummary>>> = observeEntries()
        .map { entries -> entries.map { it.toSummary() } }
        .asLoadState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoadState.Loading)
}

/** An entry without a title is listed under its first line of text. */
internal fun JournalEntry.toSummary(): EntrySummary {
    val lines = plainText.orEmpty().lines().filter { it.isNotBlank() }
    return EntrySummary(
        id = id,
        title = title ?: lines.firstOrNull() ?: "Untitled",
        excerpt = lines.drop(if (title == null) 1 else 0).joinToString(" ").ifEmpty { null },
        caption = caption(),
    )
}

internal fun JournalEntry.caption(): String =
    listOfNotNull(type.label, formatDate(createdAt), "Pinned".takeIf { isPinned }).joinToString(" · ")

internal val EntryType.label: String
    get() = when (this) {
        EntryType.THOUGHT -> "Thought"
        EntryType.NOTE -> "Note"
        EntryType.PHOTO -> "Photo"
        EntryType.FACT -> "Fact"
        EntryType.REFERENCE -> "Reference"
    }
