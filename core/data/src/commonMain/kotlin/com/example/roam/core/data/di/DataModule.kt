package com.example.roam.core.data.di

import com.example.roam.core.data.repository.SqlAttachmentRepository
import com.example.roam.core.data.repository.SqlCollectionRepository
import com.example.roam.core.data.repository.SqlJournalEntryRepository
import com.example.roam.core.data.export.ZipJournalExporter
import com.example.roam.core.data.export.ZipJournalImporter
import com.example.roam.core.data.preferences.SettingsPreferencesRepository
import com.example.roam.core.data.repository.SqlSearchHistoryRepository
import com.example.roam.core.data.repository.SqlTagRepository
import com.example.roam.core.domain.repository.AttachmentRepository
import com.example.roam.core.domain.repository.CollectionRepository
import com.example.roam.core.domain.repository.JournalEntryRepository
import com.example.roam.core.domain.export.JournalExporter
import com.example.roam.core.domain.export.JournalImporter
import com.example.roam.core.domain.preferences.PreferencesRepository
import com.example.roam.core.domain.repository.SearchHistoryRepository
import com.example.roam.core.domain.repository.TagRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module

private val DatabaseDispatcher = named("database")

/** Repository implementations. Needs `databaseModule` for the shared database. */
val dataModule: Module = module {
    // One query or transaction at a time: SQLite has a single writer, and on desktop each thread
    // opens its own connection, so parallel writes would fail with SQLITE_BUSY.
    single<CoroutineDispatcher>(DatabaseDispatcher) { Dispatchers.IO.limitedParallelism(1) }

    single<JournalEntryRepository> { SqlJournalEntryRepository(get(), get<CoroutineDispatcher>(DatabaseDispatcher)) }
    single<AttachmentRepository> { SqlAttachmentRepository(get(), get<CoroutineDispatcher>(DatabaseDispatcher)) }
    single<CollectionRepository> { SqlCollectionRepository(get(), get<CoroutineDispatcher>(DatabaseDispatcher)) }
    single<TagRepository> { SqlTagRepository(get(), get<CoroutineDispatcher>(DatabaseDispatcher)) }
    single<SearchHistoryRepository> { SqlSearchHistoryRepository(get(), get<CoroutineDispatcher>(DatabaseDispatcher), get()) }
    single<JournalExporter> {
        // Not the database dispatcher: the repositories switch to it themselves, and holding it while
        // writing gigabytes of media would stall every other query, including autosave.
        ZipJournalExporter(get(), get(), get(), get(), get(), get(), get(), Dispatchers.IO)
    }
    single<JournalImporter> {
        ZipJournalImporter(get(), get(), get(), get<CoroutineDispatcher>(DatabaseDispatcher))
    }
    single<PreferencesRepository> { SettingsPreferencesRepository(get()) }
}
