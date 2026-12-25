package com.example.roam.di

import com.example.roam.core.domain.model.IdGenerator
import com.example.roam.core.domain.usecase.CreateEntry
import com.example.roam.core.domain.usecase.DeleteEntry
import com.example.roam.core.domain.usecase.GetEntryById
import com.example.roam.core.domain.usecase.ObserveEntries
import com.example.roam.core.domain.usecase.UpdateEntry
import kotlin.time.Clock
import org.koin.core.module.Module
import org.koin.dsl.module

/** Use cases. Declared here because the domain module does not know about Koin. */
internal val domainModule: Module = module {
    single<Clock> { Clock.System }
    single<IdGenerator> { IdGenerator.Uuids }

    factory { CreateEntry(get(), get(), get(), get()) }
    factory { UpdateEntry(get(), get(), get(), get()) }
    factory { DeleteEntry(get(), get()) }
    factory { GetEntryById(get()) }
    factory { ObserveEntries(get()) }
}
