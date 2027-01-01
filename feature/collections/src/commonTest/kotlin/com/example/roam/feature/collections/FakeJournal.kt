package com.example.roam.feature.collections

import com.example.roam.core.domain.model.Attachment
import com.example.roam.core.domain.model.Collection
import com.example.roam.core.domain.model.EntryType
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.repository.AttachmentRepository
import com.example.roam.core.domain.repository.CollectionRepository
import com.example.roam.core.domain.repository.JournalEntryRepository
import com.example.roam.core.domain.usecase.AssignEntryToCollection
import com.example.roam.core.domain.usecase.CreateCollection
import com.example.roam.core.domain.usecase.DeleteCollection
import com.example.roam.core.domain.usecase.ObserveCollections
import com.example.roam.core.domain.usecase.UpdateCollection
import com.example.roam.platform.filesystem.FileStorage
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeJournal {
    var now = 1_000L
    val clock = object : Clock { override fun now() = Instant.fromEpochMilliseconds(now) }

    val entryRows = MutableStateFlow(emptyMap<String, JournalEntry>())
    val collectionRows = MutableStateFlow(emptyMap<String, Collection>())
    val attachmentRows = MutableStateFlow(emptyMap<String, Attachment>())

    val entries = object : JournalEntryRepository {
        override suspend fun create(entry: JournalEntry, attachments: List<Attachment>) =
            entryRows.update { it + (entry.id to entry) }
        override suspend fun update(entry: JournalEntry) = entryRows.update { it + (entry.id to entry) }
        override suspend fun softDelete(id: String, deletedAt: Long) =
            entryRows.update { it + (id to it.getValue(id).copy(deletedAt = deletedAt)) }
        override suspend fun getById(id: String) = entryRows.value[id]?.takeIf { it.deletedAt == null }
        override fun observeById(id: String) = entryRows.map { it[id]?.takeIf { e -> e.deletedAt == null } }
        override fun observeAll() = observe { true }
        override fun observeByCollection(collectionId: String) = observe { it.collectionId == collectionId }
        override fun search(query: String) = observe { it.title?.contains(query, true) == true }
        override fun observeByTag(tagId: String) = observe { false }
        override fun searchFiltered(criteria: com.example.roam.core.domain.usecase.SearchCriteria) = observeAll()
        override suspend fun count() = entryRows.value.values.count { it.deletedAt == null }

        private fun observe(p: (JournalEntry) -> Boolean): Flow<List<JournalEntry>> = entryRows.map { rows ->
            rows.values.filter { it.deletedAt == null && p(it) }
                .sortedWith(compareByDescending<JournalEntry> { it.isPinned }.thenByDescending { it.createdAt })
        }
    }

    /** Makes writes to collections fail, as on a full disk. */
    var failWrites = false

    val collections = object : CollectionRepository {
        override suspend fun create(collection: Collection) = collectionRows.update { it + (collection.id to collection) }
        override suspend fun update(collection: Collection) {
            if (failWrites) throw RuntimeException("disk full")
            collectionRows.update { it + (collection.id to collection) }
        }
        override suspend fun delete(id: String) {
            if (failWrites) throw RuntimeException("disk full")
            collectionRows.update { it - id }
            entryRows.update { rows -> rows.mapValues { (_, e) -> if (e.collectionId == id) e.copy(collectionId = null) else e } }
        }
        override suspend fun getById(id: String) = collectionRows.value[id]
        override fun observeAll() = collectionRows.map { rows -> rows.values.sortedBy { it.name } }
        override fun observeEntryCounts() = entryRows.map { rows ->
            rows.values.filter { it.deletedAt == null && it.collectionId != null }.groupingBy { it.collectionId!! }.eachCount()
        }
        override suspend fun count() = collectionRows.value.size
        override fun observeCovers() = collectionRows.map { rows ->
            rows.values.mapNotNull { c -> c.coverAttachmentId?.let { attachmentRows.value[it] }?.let { c.id to it.localPath } }.toMap()
        }
    }

    val attachments = object : AttachmentRepository {
        override suspend fun add(attachments: List<Attachment>) = attachmentRows.update { r -> r + attachments.associateBy { it.id } }
        override suspend fun update(attachment: Attachment) = attachmentRows.update { it + (attachment.id to attachment) }
        override suspend fun reorder(entryId: String, orderedIds: List<String>) = Unit
        override suspend fun delete(id: String) = attachmentRows.update { it - id }
        override suspend fun getById(id: String) = attachmentRows.value[id]
        override suspend fun getForEntry(entryId: String) = attachmentRows.value.values.filter { it.entryId == entryId }.sortedBy { it.sortOrder }
        override fun observeForEntry(entryId: String) = attachmentRows.map { r -> r.values.filter { it.entryId == entryId } }
        override fun observeCovers() = attachmentRows.map { emptyMap<String, String>() }
        override suspend fun count() = 0
    }

    val fileStorage = object : FileStorage {
        override suspend fun write(relativePath: String, bytes: ByteArray) = Unit
        override suspend fun read(relativePath: String): ByteArray? = null
        override suspend fun exists(relativePath: String) = false
        override suspend fun delete(relativePath: String) = false
        override suspend fun importUnique(sourceUri: String, directory: String, extension: String) = "$directory/x.$extension"
        override fun absolutePath(relativePath: String) = "/fake/$relativePath"
        override suspend fun directorySize(relativeDirectory: String) = 0L
    }

    val observeCollections = ObserveCollections(collections)
    val createCollection = CreateCollection(collections, clock)
    val updateCollection = UpdateCollection(collections, attachments, clock)
    val deleteCollection = DeleteCollection(collections)
    val assign = AssignEntryToCollection(entries, collections, clock)

    suspend fun seedEntry(id: String, title: String = id, collectionId: String? = null, createdAt: Long = 1) {
        entryRows.update { it + (id to JournalEntry(id, title, null, EntryType.NOTE, collectionId, null, null, createdAt, createdAt, false)) }
    }
}

fun <T> com.example.roam.core.domain.DomainResult<T>.value(): T = when (this) {
    is com.example.roam.core.domain.DomainResult.Success -> value
    is com.example.roam.core.domain.DomainResult.Failure -> throw AssertionError("Expected success but was $error")
}
