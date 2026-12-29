package com.example.roam.feature.home

import com.example.roam.core.domain.model.Attachment
import com.example.roam.core.domain.model.EntryType
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.repository.JournalEntryRepository
import com.example.roam.core.domain.richtext.RichTextBlock.Paragraph
import com.example.roam.core.domain.richtext.RichTextCodec
import com.example.roam.core.domain.richtext.RichTextDocument
import com.example.roam.core.domain.richtext.RichTextSpan
import com.example.roam.core.domain.usecase.ObserveEntries
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** A minimal repository that serves entries in the documented order: pinned first, then newest. */
class FakeEntries {
    val now = 1_700_000_000_000L
    val clock = object : Clock {
        override fun now() = Instant.fromEpochMilliseconds(now)
    }

    private val rows = MutableStateFlow(emptyMap<String, JournalEntry>())

    val repository = object : JournalEntryRepository {
        override suspend fun create(entry: JournalEntry, attachments: List<Attachment>) =
            rows.update { it + (entry.id to entry) }
        override suspend fun update(entry: JournalEntry) = rows.update { it + (entry.id to entry) }
        override suspend fun softDelete(id: String, deletedAt: Long) =
            rows.update { it + (id to it.getValue(id).copy(deletedAt = deletedAt)) }
        override suspend fun getById(id: String) = rows.value[id]?.takeIf { it.deletedAt == null }
        override fun observeById(id: String) = rows.map { it[id]?.takeIf { e -> e.deletedAt == null } }
        override fun observeAll(): Flow<List<JournalEntry>> = rows.map { map ->
            map.values.filter { it.deletedAt == null }
                .sortedWith(compareByDescending<JournalEntry> { it.isPinned }.thenByDescending { it.createdAt })
        }
        override fun observeByCollection(collectionId: String) = observeAll()
        override fun search(query: String) = observeAll()
        override fun observeByTag(tagId: String) = observeAll()
        override fun searchFiltered(criteria: com.example.roam.core.domain.usecase.SearchCriteria) = observeAll()
        override suspend fun count() = 0

    }

    val observeEntries = ObserveEntries(repository)

    // Home only reads covers (always empty here) and resolves absolute paths.
    val coverRepository = object : com.example.roam.core.domain.repository.AttachmentRepository {
        override suspend fun add(attachments: List<com.example.roam.core.domain.model.Attachment>) = Unit
        override suspend fun update(attachment: com.example.roam.core.domain.model.Attachment) = Unit
        override suspend fun reorder(entryId: String, orderedIds: List<String>) = Unit
        override suspend fun delete(id: String) = Unit
        override suspend fun getById(id: String) = null
        override suspend fun getForEntry(entryId: String) = emptyList<com.example.roam.core.domain.model.Attachment>()
        override fun observeForEntry(entryId: String) = MutableStateFlow(emptyList<com.example.roam.core.domain.model.Attachment>())
        override fun observeCovers() = MutableStateFlow(emptyMap<String, String>())
        override suspend fun count() = 0
    }
    val fileStorage = object : com.example.roam.platform.filesystem.FileStorage {
        override suspend fun write(relativePath: String, bytes: ByteArray) = Unit
        override suspend fun read(relativePath: String): ByteArray? = null
        override suspend fun exists(relativePath: String) = false
        override suspend fun delete(relativePath: String) = false
        override suspend fun importUnique(sourceUri: String, directory: String, extension: String) = "$directory/x.$extension"
        override fun absolutePath(relativePath: String) = "/fake/$relativePath"
        override suspend fun directorySize(relativeDirectory: String) = 0L
    }

    fun put(
        id: String,
        title: String? = id,
        text: String? = null,
        type: EntryType = EntryType.NOTE,
        createdAt: Long = now,
        isPinned: Boolean = false,
    ) {
        val content = text?.let { RichTextCodec.encode(RichTextDocument(listOf(Paragraph(listOf(RichTextSpan(it)))))) }
        rows.update {
            it + (id to JournalEntry(id, title, content, type, null, null, null, createdAt, createdAt, isPinned))
        }
    }

    suspend fun remove(id: String) = softDelete(id)
    private suspend fun softDelete(id: String) = repository.softDelete(id, now)
}
