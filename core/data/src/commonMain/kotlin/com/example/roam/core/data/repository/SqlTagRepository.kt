package com.example.roam.core.data.repository

import com.example.roam.core.data.mapper.toDomain
import com.example.roam.core.database.RoamDatabase
import com.example.roam.core.domain.model.EntryTag
import com.example.roam.core.domain.model.Tag
import com.example.roam.core.domain.repository.TagRepository
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

internal class SqlTagRepository(
    private val database: RoamDatabase,
    private val context: CoroutineContext,
) : TagRepository {
    private val queries = database.tagQueries
    private val entryTagQueries = database.entryTagQueries

    override suspend fun getOrCreate(tag: Tag): Tag = withContext(context) {
        database.transactionWithResult {
            queries.insertOrIgnore(id = tag.id, name = tag.name, normalized_name = tag.normalizedName)
            queries.selectByNormalizedName(tag.normalizedName).executeAsOne().toDomain()
        }
    }

    override suspend fun findByNormalizedName(normalizedName: String): Tag? = withContext(context) {
        queries.selectByNormalizedName(normalizedName).executeAsOneOrNull()?.toDomain()
    }

    override suspend fun rename(id: String, name: String, normalizedName: String) {
        withContext(context) { queries.updateName(name = name, normalizedName = normalizedName, id = id) }
    }

    override suspend fun delete(id: String) = withContext(context) {
        database.transaction {
            // Explicit so that per-entry tag queries are notified, which foreign key actions do not do.
            entryTagQueries.deleteByTag(id)
            queries.delete(id)
        }
    }

    override suspend fun addToEntry(entryTag: EntryTag) {
        withContext(context) { entryTagQueries.insertOrIgnore(entryTag.entryId, entryTag.tagId) }
    }

    override suspend fun removeFromEntry(entryTag: EntryTag) {
        withContext(context) { entryTagQueries.delete(entryTag.entryId, entryTag.tagId) }
    }

    override fun observeAll(): Flow<List<Tag>> = queries.selectAll().observeList(context) { it.toDomain() }

    override fun observeForEntry(entryId: String): Flow<List<Tag>> =
        queries.selectByEntry(entryId).observeList(context) { it.toDomain() }
}
