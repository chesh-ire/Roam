package com.example.roam.core.data.repository

import com.example.roam.core.data.mapper.toDomain
import com.example.roam.core.data.mapper.toRow
import com.example.roam.core.database.RoamDatabase
import com.example.roam.core.domain.model.Attachment
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.repository.JournalEntryRepository
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal class SqlJournalEntryRepository(
    private val database: RoamDatabase,
    private val context: CoroutineContext,
) : JournalEntryRepository {
    private val queries = database.journalEntryQueries

    override suspend fun create(entry: JournalEntry, attachments: List<Attachment>) = withContext(context) {
        database.transaction {
            queries.insert(entry.toRow())
            attachments.forEach { database.attachmentQueries.insert(it.toRow()) }
        }
    }

    override suspend fun update(entry: JournalEntry) {
        withContext(context) {
            val row = entry.toRow()
            // Leaves deleted_at alone, so saving a stale copy cannot bring back a deleted entry.
            queries.update(
                title = row.title,
                content = row.content,
                type = row.type,
                collectionId = row.collection_id,
                sourceUrl = row.source_url,
                locationName = row.location_name,
                createdAt = row.created_at,
                updatedAt = row.updated_at,
                isPinned = row.is_pinned,
                searchText = row.search_text,
                id = row.id,
            )
        }
    }

    override suspend fun softDelete(id: String, deletedAt: Long) = withContext(context) {
        database.transaction {
            queries.softDelete(deletedAt = deletedAt, id = id)
            database.collectionQueries.clearCoversFromEntry(id)
        }
    }

    override suspend fun getById(id: String): JournalEntry? = withContext(context) {
        queries.selectById(id).executeAsOneOrNull()?.toDomain()
    }

    override fun observeById(id: String): Flow<JournalEntry?> =
        queries.selectById(id).observeList(context) { it.toDomain() }.map { it.singleOrNull() }

    override fun observeAll(): Flow<List<JournalEntry>> =
        queries.selectAll().observeList(context) { it.toDomain() }

    override fun observeByCollection(collectionId: String): Flow<List<JournalEntry>> =
        queries.selectByCollection(collectionId).observeList(context) { it.toDomain() }

    override fun search(query: String): Flow<List<JournalEntry>> =
        queries.search(query.lowercase()).observeList(context) { it.toDomain() }

    override fun observeByTag(tagId: String): Flow<List<JournalEntry>> =
        queries.selectByTag(tagId).observeList(context) { it.toDomain() }
}
