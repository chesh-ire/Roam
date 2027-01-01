package com.example.roam.feature.search

import com.example.roam.core.domain.model.Attachment
import com.example.roam.core.domain.model.Collection
import com.example.roam.core.domain.model.EntryType
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.model.Tag
import com.example.roam.core.domain.repository.AttachmentRepository
import com.example.roam.core.domain.repository.CollectionRepository
import com.example.roam.core.domain.repository.JournalEntryRepository
import com.example.roam.core.domain.repository.SearchHistoryRepository
import com.example.roam.core.domain.repository.TagRepository
import com.example.roam.core.domain.usecase.ClearSearchHistory
import com.example.roam.core.domain.usecase.ObserveCollections
import com.example.roam.core.domain.usecase.ObserveRecentSearches
import com.example.roam.core.domain.usecase.ObserveTags
import com.example.roam.core.domain.usecase.RecordSearch
import com.example.roam.core.domain.usecase.SearchCriteria
import com.example.roam.core.domain.usecase.SearchJournal
import com.example.roam.platform.filesystem.FileStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Records each search and can add an artificial delay to prove cancellation of stale searches. */
class FakeSearch {
    val entryRows = MutableStateFlow(emptyMap<String, JournalEntry>())
    private val collectionRows = MutableStateFlow(emptyList<Collection>())
    private val tagRows = MutableStateFlow(emptyList<Tag>())
    private val history = MutableStateFlow(emptyList<String>())

    var searchDelayMillis = 0L
    val searchedFor = mutableListOf<SearchCriteria>()

    private val entries = object : JournalEntryRepository {
        override suspend fun create(entry: JournalEntry, attachments: List<Attachment>) = Unit
        override suspend fun update(entry: JournalEntry) = Unit
        override suspend fun softDelete(id: String, deletedAt: Long) = Unit
        override suspend fun getById(id: String) = entryRows.value[id]
        override fun observeById(id: String) = entryRows.map { it[id] }
        override fun observeAll() = entryRows.map { it.values.toList() }
        override fun observeByCollection(collectionId: String) = observeAll()
        override fun search(query: String) = observeAll()
        override fun observeByTag(tagId: String) = observeAll()
        override suspend fun count() = entryRows.value.size
        override fun searchFiltered(criteria: SearchCriteria): Flow<List<JournalEntry>> {
            searchedFor.add(criteria)
            return entryRows.map { rows ->
                if (searchDelayMillis > 0) delay(searchDelayMillis)
                rows.values.filter { it.title?.contains(criteria.query, true) == true }.toList()
            }
        }
    }

    private val attachments = object : AttachmentRepository {
        override suspend fun add(attachments: List<Attachment>) = Unit
        override suspend fun update(attachment: Attachment) = Unit
        override suspend fun reorder(entryId: String, orderedIds: List<String>) = Unit
        override suspend fun delete(id: String) = Unit
        override suspend fun getById(id: String) = null
        override suspend fun getForEntry(entryId: String) = emptyList<Attachment>()
        override fun observeForEntry(entryId: String) = MutableStateFlow(emptyList<Attachment>())
        override fun observeCovers() = MutableStateFlow(emptyMap<String, String>())
        override suspend fun count() = 0
    }

    private val collections = object : CollectionRepository {
        override suspend fun create(collection: Collection) = Unit
        override suspend fun update(collection: Collection) = Unit
        override suspend fun delete(id: String) = Unit
        override suspend fun getById(id: String) = collectionRows.value.find { it.id == id }
        override fun observeAll() = collectionRows
        override fun observeEntryCounts() = MutableStateFlow(emptyMap<String, Int>())
        override fun observeCovers() = MutableStateFlow(emptyMap<String, String>())
        override suspend fun count() = 0
    }

    private val tags = object : TagRepository {
        override suspend fun getOrCreate(tag: Tag) = tag
        override suspend fun findByNormalizedName(normalizedName: String) = null
        override suspend fun rename(id: String, name: String, normalizedName: String) = Unit
        override suspend fun delete(id: String) = Unit
        override suspend fun addToEntry(entryTag: com.example.roam.core.domain.model.EntryTag) = Unit
        override suspend fun removeFromEntry(entryTag: com.example.roam.core.domain.model.EntryTag) = Unit
        override fun observeAll() = tagRows
        override fun observeForEntry(entryId: String) = MutableStateFlow(emptyList<Tag>())
    }

    private val historyRepo = object : SearchHistoryRepository {
        override fun observeRecent() = history
        override suspend fun record(query: String) = history.update { (listOf(query) + it.filter { q -> q != query }).take(10) }
        override suspend fun clear() { history.value = emptyList() }
    }

    val fileStorage = object : FileStorage {
        override suspend fun write(relativePath: String, bytes: ByteArray) = Unit
        override suspend fun read(relativePath: String): ByteArray? = null
        override suspend fun exists(relativePath: String) = false
        override suspend fun delete(relativePath: String) = false
        override suspend fun importUnique(sourceUri: String, directory: String, extension: String) = ""
        override fun absolutePath(relativePath: String) = "/fake/$relativePath"
        override suspend fun directorySize(relativeDirectory: String) = 0L
    }

    fun viewModel() = SearchViewModel(
        SearchJournal(entries), ObserveRecentSearches(historyRepo), ObserveCollections(collections), ObserveTags(tags),
        RecordSearch(historyRepo), ClearSearchHistory(historyRepo), attachments, fileStorage, Dispatchers.Main,
    )

    fun put(id: String, title: String) = entryRows.update {
        it + (id to JournalEntry(id, title, null, EntryType.NOTE, null, null, null, 1, 1, false))
    }
}
