package com.example.roam.core.data

import com.example.roam.core.data.di.dataModule
import com.example.roam.core.database.DatabaseDriverFactory
import com.example.roam.core.database.DesktopDatabaseDriverFactory
import com.example.roam.core.database.databaseModule
import com.example.roam.core.domain.model.EntryTag
import com.example.roam.core.domain.repository.AttachmentRepository
import com.example.roam.core.domain.repository.CollectionRepository
import com.example.roam.core.domain.repository.JournalEntryRepository
import com.example.roam.core.domain.repository.TagRepository
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import org.koin.dsl.module

/** The real Koin graph on a real file and dispatcher. */
class FileDatabaseTest {
    private val directory = createTempDirectory("roam-data-test").toFile()

    @AfterTest
    fun tearDown() {
        directory.deleteRecursively()
    }

    @Test
    fun `journal survives reopening`() {
        val trip = collection("trip")
        val note = entry("a", content = text("Low tide"), collectionId = "trip")
        withKoin { koin ->
            koin.get<CollectionRepository>().create(trip)
            koin.get<JournalEntryRepository>().create(note, listOf(attachment("1", "a")))
            koin.get<TagRepository>().addToEntry(EntryTag("a", koin.get<TagRepository>().getOrCreate(tag("food")).id))
        }
        withKoin { koin ->
            assertEquals(listOf(trip), koin.get<CollectionRepository>().observeAll().first())
            assertEquals(listOf(note), koin.get<JournalEntryRepository>().search("tide").first())
            assertEquals(listOf(attachment("1", "a")), koin.get<AttachmentRepository>().getForEntry("a"))
            assertEquals(listOf(tag("food")), koin.get<TagRepository>().observeForEntry("a").first())
        }
    }

    @Test
    fun `parallel writes all succeed`() = withKoin { koin ->
        val entries = koin.get<JournalEntryRepository>()
        val tags = koin.get<TagRepository>()
        coroutineScope {
            repeat(50) { i ->
                launch(Dispatchers.Default) {
                    entries.create(entry("$i"))
                    tags.addToEntry(EntryTag("$i", tags.getOrCreate(tag("tag-$i", "Food")).id))
                }
            }
        }
        assertEquals(50, entries.observeAll().first().size)
        assertEquals(1, tags.observeAll().first().size)
    }

    private fun withKoin(block: suspend (Koin) -> Unit) {
        val app = koinApplication {
            modules(databaseModule, dataModule, module {
                single<DatabaseDriverFactory> { DesktopDatabaseDriverFactory(directory) }
            })
        }
        try {
            runBlocking { block(app.koin) }
        } finally {
            app.close()
        }
    }
}
