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
    }

    val observeEntries = ObserveEntries(repository)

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
