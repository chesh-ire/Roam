package com.example.roam.di

import com.example.roam.core.data.di.dataModule
import com.example.roam.core.data.preferences.observableSettingsModule
import com.example.roam.core.database.databaseModule
import com.example.roam.platform.filesystem.documentExporterModule
import com.example.roam.platform.filesystem.fileStorageModule
import com.example.roam.platform.media.archivePickerModule
import com.example.roam.platform.media.mediaModule
import com.example.roam.platform.permissions.permissionsModule
import com.example.roam.feature.collections.di.collectionsModule
import com.example.roam.feature.search.di.searchModule
import com.example.roam.feature.settings.di.settingsModule
import com.example.roam.feature.home.di.homeModule
import com.example.roam.feature.journal.di.journalModule
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration

/** Every Koin module in the app. Add a module here when a core, feature or platform module gains one. */
internal val appModules: List<Module> = listOf(
    databaseModule,
    fileStorageModule,
    observableSettingsModule,
    documentExporterModule,
    mediaModule,
    archivePickerModule,
    permissionsModule,
    dataModule,
    domainModule,
    homeModule,
    journalModule,
    collectionsModule,
    searchModule,
    settingsModule,
)

/**
 * Starts Koin once per process, from each platform's entry point.
 * [platformDeclaration] adds platform-only configuration such as `androidContext`. It runs after
 * [appModules] load, so modules it declares override app definitions (used by tests).
 */
fun initKoin(platformDeclaration: KoinAppDeclaration = {}): KoinApplication = startKoin {
    modules(appModules)
    platformDeclaration()
}
