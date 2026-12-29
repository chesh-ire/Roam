package com.example.roam.feature.journal

import com.example.roam.core.domain.model.Collection
import com.example.roam.core.domain.model.IdGenerator
import com.example.roam.core.domain.model.EntryType
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.repository.AttachmentRepository
import com.example.roam.core.domain.repository.CollectionRepository
import com.example.roam.core.domain.repository.JournalEntryRepository
import com.example.roam.core.domain.repository.TagRepository
import com.example.roam.core.domain.model.EntryTag
import com.example.roam.core.domain.model.Tag
import com.example.roam.core.domain.richtext.RichTextBlock.Paragraph
import com.example.roam.core.domain.richtext.RichTextCodec
import com.example.roam.core.domain.richtext.RichTextDocument
import com.example.roam.core.domain.richtext.RichTextSpan
import com.example.roam.core.domain.usecase.CreateEntry
import com.example.roam.core.domain.usecase.DeleteEntry
import com.example.roam.core.domain.usecase.GetEntryById
import com.example.roam.core.domain.usecase.AddTagToEntry
import com.example.roam.core.domain.usecase.AssignEntryToCollection
import com.example.roam.core.domain.usecase.ObserveCollections
import com.example.roam.core.domain.usecase.ObserveEntries
import com.example.roam.core.domain.usecase.RemoveTagFromEntry
import com.example.roam.core.domain.usecase.UpdateEntry
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * Minimal in-memory repositories for ViewModel tests, following the Step 7/8 contracts, with a
 * clock the test advances and switches that make writes fail.
 */
class FakeJournal {
    var now = 1_000L
    val clock = object : Clock {
        override fun now() = Instant.fromEpochMilliseconds(now)
    }
    val ids = IdGenerator.Uuids

    var failWrites = false
    private val entries = MutableStateFlow(emptyMap<String, JournalEntry>())
    private val collections = MutableStateFlow(emptyMap<String, Collection>())

    val entryRepository = object : JournalEntryRepository {
        override suspend fun create(entry: JournalEntry, attachments: List<com.example.roam.core.domain.model.Attachment>) {
            failIfAsked()
            entries.update { it + (entry.id to entry) }
        }

        override suspend fun update(entry: JournalEntry) {
            failIfAsked()
            entries.update { if (it[entry.id]?.deletedAt != null) it else it + (entry.id to entry) }
        }

        override suspend fun softDelete(id: String, deletedAt: Long) {
            failIfAsked()
            entries.update { it + (id to it.getValue(id).copy(deletedAt = deletedAt)) }
        }

        override suspend fun getById(id: String) = live()[id]
        override fun observeById(id: String) = entries.map { it[id]?.takeIf { e -> e.deletedAt == null } }
        override fun observeAll(): Flow<List<JournalEntry>> = entries.map { timeline(it.values) }
        override fun observeByCollection(collectionId: String) =
            entries.map { timeline(it.values.filter { e -> e.collectionId == collectionId }) }
        override fun search(query: String) =
            entries.map { timeline(it.values.filter { e -> e.title?.contains(query, true) == true }) }

        override fun observeByTag(tagId: String) = entries.map { timeline(emptyList()) }
        override fun searchFiltered(criteria: com.example.roam.core.domain.usecase.SearchCriteria) = entries.map { timeline(emptyList()) }
        override suspend fun count() = 0


        private fun timeline(values: Iterable<JournalEntry>) = values.filter { it.deletedAt == null }
            .sortedWith(compareByDescending<JournalEntry> { it.isPinned }.thenByDescending { it.createdAt })
    }

    val collectionRepository = object : CollectionRepository {
        override suspend fun create(collection: Collection) = collections.update { it + (collection.id to collection) }
        override suspend fun update(collection: Collection) = collections.update { it + (collection.id to collection) }
        override suspend fun delete(id: String) = collections.update { it - id }
        override suspend fun getById(id: String) = collections.value[id]
        override fun observeAll() = collections.map { it.values.toList() }
        override fun observeEntryCounts() = entries.map { rows ->
            rows.values.filter { it.deletedAt == null && it.collectionId != null }.groupingBy { it.collectionId!! }.eachCount()
        }
        override fun observeCovers() = MutableStateFlow(emptyMap<String, String>())
        override suspend fun count() = 0
    }

    val attachmentRepository = object : AttachmentRepository {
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

    private val tagRows = MutableStateFlow(emptyMap<String, Tag>())
    private val entryTagRows = MutableStateFlow(emptySet<EntryTag>())

    val tagRepository = object : TagRepository {
        override suspend fun getOrCreate(tag: Tag): Tag =
            tagRows.value.values.find { it.normalizedName == tag.normalizedName }
                ?: tag.also { tagRows.update { rows -> rows + (tag.id to tag) } }
        override suspend fun findByNormalizedName(normalizedName: String) =
            tagRows.value.values.find { it.normalizedName == normalizedName }
        override suspend fun rename(id: String, name: String, normalizedName: String) =
            tagRows.update { it + (id to it.getValue(id).copy(name = name, normalizedName = normalizedName)) }
        override suspend fun delete(id: String) {
            tagRows.update { it - id }
            entryTagRows.update { rows -> rows.filterNot { it.tagId == id }.toSet() }
        }
        override suspend fun addToEntry(entryTag: EntryTag) = entryTagRows.update { it + entryTag }
        override suspend fun removeFromEntry(entryTag: EntryTag) = entryTagRows.update { it - entryTag }
        override fun observeAll() = tagRows.map { rows -> rows.values.sortedBy { it.normalizedName } }
        override fun observeForEntry(entryId: String) = entryTagRows.map { rows ->
            rows.filter { it.entryId == entryId }.map { tagRows.value.getValue(it.tagId) }.sortedBy { it.normalizedName }
        }
    }

    val addTagToEntry = AddTagToEntry(entryRepository, tagRepository, ids)
    val removeTagFromEntry = RemoveTagFromEntry(entryRepository, tagRepository)
    val assignEntryToCollection = AssignEntryToCollection(entryRepository, collectionRepository, clock)
    val observeCollectionsUseCase = ObserveCollections(collectionRepository)

    val createEntry = CreateEntry(entryRepository, collectionRepository, clock, ids)
    val updateEntry = UpdateEntry(entryRepository, attachmentRepository, collectionRepository, clock)
    val deleteEntry = DeleteEntry(entryRepository, clock)
    val getEntryById = GetEntryById(entryRepository)
    val observeEntries = ObserveEntries(entryRepository)

    private val uuids = mutableMapOf<String, String>()

    /** A stable canonical UUID for a short test key, so domain id validation passes. */
    fun uuid(key: String): String = uuids.getOrPut(key) { IdGenerator.Uuids.newId() }

    fun live() = entries.value.filterValues { it.deletedAt == null }

    suspend fun seed(
        id: String,
        title: String? = id,
        text: String? = null,
        content: String? = text?.let { paragraph(it) },
        type: EntryType = EntryType.NOTE,
        createdAt: Long = 1,
        isPinned: Boolean = false,
        collectionId: String? = null,
    ): JournalEntry {
        val realId = uuid(id)
        val entry = JournalEntry(realId, title, content, type, collectionId, null, null, createdAt, createdAt, isPinned)
        entries.update { it + (realId to entry) }
        return entry
    }

    private fun failIfAsked() {
        if (failWrites) throw RuntimeException("write failed")
    }

    companion object {
        fun paragraph(text: String) =
            RichTextCodec.encode(RichTextDocument(listOf(Paragraph(listOf(RichTextSpan(text))))))
    }
}
