package com.example.roam.core.database

import java.io.File
import org.koin.core.module.Module
import org.koin.dsl.module

actual val databaseModule: Module = module {
    single<DatabaseDriverFactory> {
        DesktopDatabaseDriverFactory(File(System.getProperty("user.home"), ".roam"))
    }
}
