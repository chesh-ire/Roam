package com.example.roam.core.domain.model

/**
 * A named group of entries. Membership is held by [JournalEntry.collectionId], so an entry is in
 * at most one collection.
 *
 * @property createdAt UTC epoch milliseconds, as is [updatedAt].
 */
data class Collection(
    val id: String,
    val name: String,
    val description: String?,
    val coverAttachmentId: String?,
    val createdAt: Long,
    val updatedAt: Long,
)
