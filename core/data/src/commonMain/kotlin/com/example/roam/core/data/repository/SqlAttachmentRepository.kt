package com.example.roam.core.data.repository

import com.example.roam.core.data.mapper.toDomain
import com.example.roam.core.data.mapper.toRow
import com.example.roam.core.database.RoamDatabase
import com.example.roam.core.domain.model.Attachment
import com.example.roam.core.domain.repository.AttachmentRepository
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal class SqlAttachmentRepository(
    private val database: RoamDatabase,
    private val context: CoroutineContext,
) : AttachmentRepository {
    private val queries = database.attachmentQueries

    override suspend fun add(attachments: List<Attachment>) = withContext(context) {
        database.transaction {
            attachments.forEach { queries.insert(it.toRow()) }
        }
    }

    override suspend fun update(attachment: Attachment) {
        withContext(context) {
            val row = attachment.toRow()
            queries.update(
                entryId = row.entry_id,
                localPath = row.local_path,
                mimeType = row.mime_type,
                caption = row.caption,
                sortOrder = row.sort_order,
                createdAt = row.created_at,
                id = row.id,
            )
        }
    }

    override suspend fun reorder(entryId: String, orderedIds: List<String>) = withContext(context) {
        database.transaction {
            orderedIds.forEachIndexed { index, id ->
                queries.updateSortOrder(sortOrder = index.toLong(), id = id, entryId = entryId)
            }
        }
    }

    override suspend fun delete(id: String) = withContext(context) {
        database.transaction {
            // The foreign key would do this too, but SQLDelight does not notify queries about
            // rows changed by foreign key actions.
            database.collectionQueries.clearCover(id)
            queries.delete(id)
        }
    }

    override suspend fun getById(id: String): Attachment? = withContext(context) {
        queries.selectById(id).executeAsOneOrNull()?.toDomain()
    }

    override suspend fun getForEntry(entryId: String): List<Attachment> = withContext(context) {
        queries.selectByEntry(entryId).executeAsList().map { it.toDomain() }
    }

    override fun observeForEntry(entryId: String): Flow<List<Attachment>> =
        queries.selectByEntry(entryId).observeList(context) { it.toDomain() }

    override fun observeCovers(): Flow<Map<String, String>> =
        queries.selectCovers().observeList(context) { it.entry_id to it.local_path }.map { it.toMap() }

    override suspend fun count(): Int = withContext(context) { queries.countAll().executeAsOne().toInt() }
}
