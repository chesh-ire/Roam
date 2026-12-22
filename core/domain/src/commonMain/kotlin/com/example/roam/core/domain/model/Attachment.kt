package com.example.roam.core.domain.model

/**
 * A file belonging to an entry. Only the reference is modelled; the bytes stay on disk.
 *
 * @property localPath path relative to the app's storage root. Never absolute, because the root
 * can move between app updates (it does on iOS).
 * @property sortOrder zero-based position within the entry.
 * @property createdAt UTC epoch milliseconds.
 */
data class Attachment(
    val id: String,
    val entryId: String,
    val localPath: String,
    val mimeType: String,
    val caption: String?,
    val sortOrder: Int,
    val createdAt: Long,
)
