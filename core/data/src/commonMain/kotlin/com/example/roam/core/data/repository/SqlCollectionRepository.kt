package com.example.roam.core.data.repository

import com.example.roam.core.data.mapper.toDomain
import com.example.roam.core.data.mapper.toRow
import com.example.roam.core.database.RoamDatabase
import com.example.roam.core.domain.model.Collection
import com.example.roam.core.domain.repository.CollectionRepository
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal class SqlCollectionRepository(
    private val database: RoamDatabase,
    private val context: CoroutineContext,
) : CollectionRepository {
    private val queries = database.collectionQueries

    override suspend fun create(collection: Collection) {
        withContext(context) { queries.insert(collection.toRow()) }
    }

    override suspend fun update(collection: Collection) {
        withContext(context) {
            val row = collection.toRow()
            queries.update(
                name = row.name,
                description = row.description,
                coverAttachmentId = row.cover_attachment_id,
                createdAt = row.created_at,
                updatedAt = row.updated_at,
                id = row.id,
            )
        }
    }

    override suspend fun delete(id: String) = withContext(context) {
        database.transaction {
            // Explicit so that entry queries are notified, which foreign key actions do not do.
            database.journalEntryQueries.clearCollection(id)
            queries.delete(id)
        }
    }

    override suspend fun getById(id: String): Collection? = withContext(context) {
        queries.selectById(id).executeAsOneOrNull()?.toDomain()
    }

    override fun observeAll(): Flow<List<Collection>> =
        queries.selectAll().observeList(context) { it.toDomain() }

    override fun observeEntryCounts(): Flow<Map<String, Int>> =
        database.journalEntryQueries.selectCollectionEntryCounts()
            .observeList(context) { it.collection_id!! to it.count.toInt() }
            .map { it.toMap() }

    override fun observeCovers(): Flow<Map<String, String>> =
        queries.selectCovers().observeList(context) { it.id to it.local_path }.map { it.toMap() }

    override suspend fun count(): Int = withContext(context) { queries.countAll().executeAsOne().toInt() }
}
