package com.example.roam.core.domain.model

/**
 * One entry in the journal. Its attachments and tags are stored separately and refer to it by [id].
 *
 * @property id canonical UUID, see [isValidId].
 * @property content rich text as versioned JSON, see
 * [RichTextCodec][com.example.roam.core.domain.richtext.RichTextCodec]. Null when there is no text.
 * @property createdAt UTC epoch milliseconds, as are [updatedAt] and [deletedAt].
 * @property deletedAt when the entry was deleted, or null while it is live.
 */
data class JournalEntry(
    val id: String,
    val title: String?,
    val content: String?,
    val type: EntryType,
    val collectionId: String?,
    val sourceUrl: String?,
    val locationName: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val isPinned: Boolean = false,
    val deletedAt: Long? = null,
)

enum class EntryType { THOUGHT, NOTE, PHOTO, FACT, REFERENCE }
