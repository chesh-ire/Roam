package com.example.roam.di

import com.example.roam.ROAM_VERSION
import com.example.roam.core.common.AppInfo
import com.example.roam.core.domain.model.IdGenerator
import com.example.roam.core.domain.usecase.AddTagToEntry
import com.example.roam.core.domain.usecase.AssignEntryToCollection
import com.example.roam.core.domain.usecase.ClearSearchHistory
import com.example.roam.core.domain.usecase.CreateCollection
import com.example.roam.core.domain.usecase.CreateEntry
import com.example.roam.core.domain.usecase.CreateTag
import com.example.roam.core.domain.usecase.DeleteCollection
import com.example.roam.core.domain.usecase.DeleteEntry
import com.example.roam.core.domain.usecase.DeleteTag
import com.example.roam.core.domain.usecase.ExportJournal
import com.example.roam.core.domain.usecase.GetEntryById
import com.example.roam.core.domain.usecase.ImportJournal
import com.example.roam.core.domain.usecase.InspectImport
import com.example.roam.core.domain.usecase.ObserveCollections
import com.example.roam.core.domain.usecase.ObserveEntries
import com.example.roam.core.domain.usecase.ObserveEntriesByTag
import com.example.roam.core.domain.usecase.ObserveRecentSearches
import com.example.roam.core.domain.usecase.ObserveTags
import com.example.roam.core.domain.usecase.RecordSearch
import com.example.roam.core.domain.usecase.RemoveTagFromEntry
import com.example.roam.core.domain.usecase.RenameTag
import com.example.roam.core.domain.usecase.SearchJournal
import com.example.roam.core.domain.usecase.UpdateCollection
import com.example.roam.core.domain.usecase.UpdateEntry
import kotlin.time.Clock
import org.koin.core.module.Module
import org.koin.dsl.module

/** Use cases. Declared here because the domain module does not know about Koin. */
internal val domainModule: Module = module {
    single<Clock> { Clock.System }
    single<IdGenerator> { IdGenerator.Uuids }
    single { AppInfo(version = ROAM_VERSION) }

    factory { CreateEntry(get(), get(), get(), get()) }
    factory { UpdateEntry(get(), get(), get(), get()) }
    factory { DeleteEntry(get(), get()) }
    factory { GetEntryById(get()) }
    factory { ObserveEntries(get()) }

    factory { ObserveCollections(get()) }
    factory { CreateCollection(get(), get(), get()) }
    factory { UpdateCollection(get(), get(), get()) }
    factory { DeleteCollection(get()) }
    factory { AssignEntryToCollection(get(), get(), get()) }

    factory { ObserveTags(get()) }
    factory { ObserveEntriesByTag(get()) }
    factory { AddTagToEntry(get(), get(), get()) }
    factory { RemoveTagFromEntry(get(), get()) }
    factory { CreateTag(get(), get()) }
    factory { RenameTag(get()) }
    factory { DeleteTag(get()) }

    factory { SearchJournal(get()) }
    factory { ObserveRecentSearches(get()) }
    factory { RecordSearch(get()) }
    factory { ClearSearchHistory(get()) }
    factory { ExportJournal(get()) }
    factory { InspectImport(get()) }
    factory { ImportJournal(get()) }
}
