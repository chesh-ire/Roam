package com.example.roam.core.data.mapper

import com.example.roam.core.database.Journal_entry
import com.example.roam.core.domain.model.EntryType
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.richtext.RichTextCodec
import com.example.roam.core.domain.richtext.RichTextDecodeResult

/**
 * Content is passed through as stored, even if it is not readable: whoever displays it decodes it
 * with [RichTextCodec], which reports bad content instead of throwing.
 */
internal fun Journal_entry.toDomain() = JournalEntry(
    id = id,
    title = title,
    content = content,
    // An unknown type must not make the whole journal unreadable.
    type = EntryType.entries.find { it.name == type } ?: EntryType.NOTE,
    collectionId = collection_id,
    sourceUrl = source_url,
    locationName = location_name,
    createdAt = created_at,
    updatedAt = updated_at,
    isPinned = is_pinned,
    deletedAt = deleted_at,
)

internal fun JournalEntry.toRow() = Journal_entry(
    id = id,
    title = title,
    content = content,
    type = type.name,
    collection_id = collectionId,
    source_url = sourceUrl,
    location_name = locationName,
    created_at = createdAt,
    updated_at = updatedAt,
    is_pinned = isPinned,
    deleted_at = deletedAt,
    search_text = searchText(),
)

/** What the `search` query matches against. Content that cannot be decoded is not searchable. */
private fun JournalEntry.searchText(): String {
    val decoded = content?.let(RichTextCodec::decode) as? RichTextDecodeResult.Success
    return listOfNotNull(title, decoded?.document?.plainText).joinToString("\n").lowercase()
}
