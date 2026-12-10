package com.example.roam.core.database

import app.cash.sqldelight.db.SqlDriver
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.dsl.onClose

/** Provides the platform [DatabaseDriverFactory]. */
internal expect val platformDatabaseModule: Module

/**
 * Database graph. Driver and database are singletons: the file is opened (and created or
 * migrated) lazily on first use, then shared by every repository for the life of the process.
 */
val databaseModule: Module = module {
    includes(platformDatabaseModule)

    single { RoamDatabaseFactory(get()) }
    single<SqlDriver> { get<RoamDatabaseFactory>().createDriver() } onClose { it?.close() }
    single { get<RoamDatabaseFactory>().createDatabase(get()) }
}
