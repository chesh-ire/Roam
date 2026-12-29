package com.example.roam.feature.settings

import com.example.roam.core.domain.model.Attachment
import com.example.roam.core.domain.model.Collection
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.preferences.AppPreferences
import com.example.roam.core.domain.preferences.PreferencesRepository
import com.example.roam.core.domain.preferences.ThemePreference
import com.example.roam.core.domain.repository.AttachmentRepository
import com.example.roam.core.domain.repository.CollectionRepository
import com.example.roam.core.domain.repository.JournalEntryRepository
import com.example.roam.core.domain.usecase.SearchCriteria
import com.example.roam.core.domain.usecase.SearchSort
import kotlinx.coroutines.flow.MutableStateFlow

/** Minimal fakes for the Settings ViewModel test: only [count] and preference state matter here. */
object SettingsTestFakes {
    fun preferences() = object : PreferencesRepository {
        override val preferences = MutableStateFlow(AppPreferences())
        override fun setTheme(theme: ThemePreference) { preferences.value = preferences.value.copy(theme = theme) }
        override fun setJournalSort(sort: SearchSort) { preferences.value = preferences.value.copy(journalSort = sort) }
    }

    fun entries(count: () -> Int) = object : JournalEntryRepository {
        override suspend fun create(entry: JournalEntry, attachments: List<Attachment>) = Unit
        override suspend fun update(entry: JournalEntry) = Unit
        override suspend fun softDelete(id: String, deletedAt: Long) = Unit
        override suspend fun getById(id: String): JournalEntry? = null
        override fun observeById(id: String) = MutableStateFlow<JournalEntry?>(null)
        override fun observeAll() = MutableStateFlow(emptyList<JournalEntry>())
        override fun observeByCollection(collectionId: String) = observeAll()
        override fun search(query: String) = observeAll()
        override fun observeByTag(tagId: String) = observeAll()
        override fun searchFiltered(criteria: SearchCriteria) = observeAll()
        override suspend fun count() = count()
    }

    fun collections(count: () -> Int) = object : CollectionRepository {
        override suspend fun create(collection: Collection) = Unit
        override suspend fun update(collection: Collection) = Unit
        override suspend fun delete(id: String) = Unit
        override suspend fun getById(id: String): Collection? = null
        override fun observeAll() = MutableStateFlow(emptyList<Collection>())
        override fun observeEntryCounts() = MutableStateFlow(emptyMap<String, Int>())
        override fun observeCovers() = MutableStateFlow(emptyMap<String, String>())
        override suspend fun count() = count()
    }

    fun attachments(count: () -> Int) = object : AttachmentRepository {
        override suspend fun add(attachments: List<Attachment>) = Unit
        override suspend fun update(attachment: Attachment) = Unit
        override suspend fun reorder(entryId: String, orderedIds: List<String>) = Unit
        override suspend fun delete(id: String) = Unit
        override suspend fun getById(id: String): Attachment? = null
        override suspend fun getForEntry(entryId: String) = emptyList<Attachment>()
        override fun observeForEntry(entryId: String) = MutableStateFlow(emptyList<Attachment>())
        override fun observeCovers() = MutableStateFlow(emptyMap<String, String>())
        override suspend fun count() = count()
    }
}
