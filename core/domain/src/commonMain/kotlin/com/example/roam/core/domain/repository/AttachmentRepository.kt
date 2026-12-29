package com.example.roam.core.domain.repository

import com.example.roam.core.domain.model.Attachment
import kotlinx.coroutines.flow.Flow

/** Stores references to attached files, not the files themselves. Lists follow `sortOrder`. */
interface AttachmentRepository {
    suspend fun add(attachments: List<Attachment>)

    suspend fun update(attachment: Attachment)

    /** Sets `sortOrder` from the position of each id in [orderedIds], which lists all of the entry's attachments. */
    suspend fun reorder(entryId: String, orderedIds: List<String>)

    /** Removes the reference only; the caller deletes the file. */
    suspend fun delete(id: String)

    suspend fun getById(id: String): Attachment?

    suspend fun getForEntry(entryId: String): List<Attachment>

    fun observeForEntry(entryId: String): Flow<List<Attachment>>

    /** The first image path of every entry that has one, keyed by entry id, for list thumbnails. */
    fun observeCovers(): Flow<Map<String, String>>

    suspend fun count(): Int
}
