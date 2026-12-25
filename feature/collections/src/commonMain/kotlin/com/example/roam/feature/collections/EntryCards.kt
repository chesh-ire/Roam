package com.example.roam.feature.collections

import com.example.roam.core.common.formatDate
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.model.label
import com.example.roam.core.domain.richtext.summaryText

/** An entry as shown in a list, reusing the design system's entry item. */
data class EntryCard(
    val id: String,
    val title: String,
    val excerpt: String?,
    val meta: String,
    val pinned: Boolean,
)

internal fun JournalEntry.toCard(): EntryCard {
    val summary = summaryText()
    return EntryCard(
        id = id,
        title = summary.title ?: "Untitled",
        excerpt = summary.preview,
        meta = listOfNotNull(type.label, formatDate(createdAt), "Pinned".takeIf { isPinned }).joinToString(" · "),
        pinned = isPinned,
    )
}
