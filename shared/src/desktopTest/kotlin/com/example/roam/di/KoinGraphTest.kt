package com.example.roam.di

import com.example.roam.core.database.DatabaseDriverFactory
import com.example.roam.core.database.DesktopDatabaseDriverFactory
import com.example.roam.core.database.RoamDatabase
import com.example.roam.core.domain.repository.AttachmentRepository
import com.example.roam.core.domain.repository.CollectionRepository
import com.example.roam.core.domain.repository.JournalEntryRepository
import com.example.roam.core.domain.repository.TagRepository
import com.example.roam.feature.home.HomeViewModel
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.koin.test.verify.verifyAll

class KoinGraphTest {
    private val databaseDirectory = createTempDirectory("roam-koin-test").toFile()

    @AfterTest
    fun tearDown() {
        stopKoin() // closes the SqlDriver
        databaseDirectory.deleteRecursively()
    }

    @Test
    fun `all definitions have resolvable dependencies`() {
        appModules.verifyAll()
    }

    @Test
    fun `app graph resolves at runtime`() {
        val koin = initKoin {
            // Keep the test database out of the user's real data directory.
            modules(module {
                single<DatabaseDriverFactory> { DesktopDatabaseDriverFactory(databaseDirectory) }
            })
        }.koin
        assertNotNull(koin.get<HomeViewModel>())
        assertSame(koin.get<RoamDatabase>(), koin.get<RoamDatabase>())
        assertSame(koin.get<JournalEntryRepository>(), koin.get<JournalEntryRepository>())
        assertNotNull(koin.get<AttachmentRepository>())
        assertNotNull(koin.get<CollectionRepository>())
        assertNotNull(koin.get<TagRepository>())
    }
}
