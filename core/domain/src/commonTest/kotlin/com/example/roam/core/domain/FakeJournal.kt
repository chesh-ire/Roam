package com.example.roam.core.domain

import com.example.roam.core.domain.model.Attachment
import com.example.roam.core.domain.model.Collection
import com.example.roam.core.domain.model.EntryTag
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.model.Tag
import com.example.roam.core.domain.repository.AttachmentRepository
import com.example.roam.core.domain.repository.CollectionRepository
import com.example.roam.core.domain.repository.JournalEntryRepository
import com.example.roam.core.domain.repository.TagRepository
import com.example.roam.core.domain.richtext.RichTextCodec
import com.example.roam.core.domain.richtext.RichTextDecodeResult
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory repositories that follow the documented contracts, plus a clock the test sets. */
class FakeJournal {
    var now = 1_000L
    val clock = object : Clock {
        override fun now() = Instant.fromEpochMilliseconds(now)
    }

    val entryRows = MutableStateFlow(emptyMap<String, JournalEntry>())
    val attachmentRows = MutableStateFlow(emptyMap<String, Attachment>())
    val collectionRows = MutableStateFlow(emptyMap<String, Collection>())
    val tagRows = MutableStateFlow(emptyMap<String, Tag>())
    val entryTagRows = MutableStateFlow(emptySet<EntryTag>())

    val entries = object : JournalEntryRepository {
        override suspend fun create(entry: JournalEntry, attachments: List<Attachment>) {
            entryRows.update { it + (entry.id to entry) }
            attachmentRows.update { rows -> rows + attachments.associateBy { it.id } }
        }

        override suspend fun update(entry: JournalEntry) = entryRows.update { it + (entry.id to entry) }

        override suspend fun softDelete(id: String, deletedAt: Long) =
            entryRows.update { it + (id to it.getValue(id).copy(deletedAt = deletedAt)) }

        override suspend fun getById(id: String) = entryRows.value[id]?.takeIf { it.deletedAt == null }

        override fun observeById(id: String) = entryRows.map { rows -> rows[id]?.takeIf { it.deletedAt == null } }

        override fun observeAll() = observe { true }

        override fun observeByCollection(collectionId: String) = observe { it.collectionId == collectionId }

        override fun search(query: String) = observe { entry ->
            val decoded = entry.content?.let(RichTextCodec::decode) as? RichTextDecodeResult.Success
            listOfNotNull(entry.title, decoded?.document?.plainText).any { it.contains(query, ignoreCase = true) }
        }

        override fun observeByTag(tagId: String) = observe { entry ->
            entryTagRows.value.any { it.entryId == entry.id && it.tagId == tagId }
        }
        override suspend fun count() = entryRows.value.values.count { it.deletedAt == null }

        override fun searchFiltered(criteria: com.example.roam.core.domain.usecase.SearchCriteria) = entryRows.map { rows ->
            rows.values.filter { e ->
                e.deletedAt == null &&
                    (criteria.query.isBlank() || e.title?.contains(criteria.query, true) == true) &&
                    (criteria.types.isEmpty() || e.type in criteria.types) &&
                    (criteria.collectionId == null || e.collectionId == criteria.collectionId) &&
                    (!criteria.pinnedOnly || e.isPinned)
            }.sortedByDescending { it.createdAt }
        }


        private fun observe(matches: (JournalEntry) -> Boolean): Flow<List<JournalEntry>> = entryRows.map { rows ->
            rows.values.filter { it.deletedAt == null && matches(it) }
                .sortedWith(compareByDescending<JournalEntry> { it.isPinned }.thenByDescending { it.createdAt })
        }
    }

    val attachments = object : AttachmentRepository {
        override suspend fun add(attachments: List<Attachment>) =
            attachmentRows.update { rows -> rows + attachments.associateBy { it.id } }

        override suspend fun update(attachment: Attachment) =
            attachmentRows.update { it + (attachment.id to attachment) }

        override suspend fun reorder(entryId: String, orderedIds: List<String>) = attachmentRows.update { rows ->
            rows + orderedIds.mapIndexed { index, id -> id to rows.getValue(id).copy(sortOrder = index) }
        }

        override suspend fun delete(id: String) = attachmentRows.update { it - id }

        override suspend fun getById(id: String) = attachmentRows.value[id]

        override suspend fun getForEntry(entryId: String) = attachmentRows.value.forEntry(entryId)

        override fun observeForEntry(entryId: String) = attachmentRows.map { it.forEntry(entryId) }

        override suspend fun count() = attachmentRows.value.size

        override fun observeCovers() = attachmentRows.map { rows ->
            rows.values.groupBy { it.entryId }
                .mapValues { (_, list) -> list.minByOrNull { a -> a.sortOrder }!!.localPath }
        }

        private fun Map<String, Attachment>.forEntry(entryId: String) =
            values.filter { it.entryId == entryId }.sortedBy { it.sortOrder }
    }

    val collections = object : CollectionRepository {
        override suspend fun create(collection: Collection) = update(collection)

        override suspend fun update(collection: Collection) =
            collectionRows.update { it + (collection.id to collection) }

        override suspend fun delete(id: String) {
            collectionRows.update { it - id }
            entryRows.update { rows ->
                rows.mapValues { (_, entry) -> if (entry.collectionId == id) entry.copy(collectionId = null) else entry }
            }
        }

        override suspend fun getById(id: String) = collectionRows.value[id]

        override fun observeAll() = collectionRows.map { rows -> rows.values.sortedBy { it.name } }

        override fun observeEntryCounts() = entryRows.map { rows ->
            rows.values.filter { it.deletedAt == null && it.collectionId != null }
                .groupingBy { it.collectionId!! }.eachCount()
        }

        override suspend fun count() = collectionRows.value.size

        override fun observeCovers() = collectionRows.map { rows ->
            rows.values.mapNotNull { collection ->
                collection.coverAttachmentId?.let { attachmentRows.value[it] }?.let { collection.id to it.localPath }
            }.toMap()
        }
    }

    val tags = object : TagRepository {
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
}

fun <T> DomainResult<T>.value(): T = when (this) {
    is DomainResult.Success -> value
    is DomainResult.Failure -> throw AssertionError("Expected success but was $error")
}
