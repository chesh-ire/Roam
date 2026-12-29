package com.example.roam.core.domain.repository

import com.example.roam.core.domain.model.Attachment
import com.example.roam.core.domain.model.JournalEntry
import kotlinx.coroutines.flow.Flow

/**
 * Stores entries. Every read leaves out deleted entries, and lists put pinned entries first, then
 * the most recently created.
 */
interface JournalEntryRepository {
    /** Stores [entry] together with its [attachments]: either all of them are saved or none. */
    suspend fun create(entry: JournalEntry, attachments: List<Attachment> = emptyList())

    suspend fun update(entry: JournalEntry)

    /**
     * Marks the entry as deleted, keeping its data, attachments and tags. Collections that use one
     * of its attachments as their cover lose that cover.
     */
    suspend fun softDelete(id: String, deletedAt: Long)

    suspend fun getById(id: String): JournalEntry?

    /** Emits null while there is no such entry, including once it is deleted. */
    fun observeById(id: String): Flow<JournalEntry?>

    fun observeAll(): Flow<List<JournalEntry>>

    fun observeByCollection(collectionId: String): Flow<List<JournalEntry>>

    /**
     * Entries whose title or text contains [query], ignoring case. Matches the text a reader sees
     * (`RichTextDocument.plainText`), not the JSON around it.
     */
    fun search(query: String): Flow<List<JournalEntry>>

    /** Entries carrying the given tag, in the same order as the timeline. */
    fun observeByTag(tagId: String): Flow<List<JournalEntry>>

    /**
     * Entries matching [criteria], filtered and sorted in the database. Searches title and text,
     * type, collection name and tag names; excludes deleted entries.
     */
    fun searchFiltered(criteria: com.example.roam.core.domain.usecase.SearchCriteria): Flow<List<JournalEntry>>

    /** The number of live entries, counted in the database. */
    suspend fun count(): Int
}
