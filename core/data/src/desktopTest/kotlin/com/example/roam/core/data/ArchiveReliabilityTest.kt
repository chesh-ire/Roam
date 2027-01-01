package com.example.roam.core.data

import com.example.roam.core.common.AppInfo
import com.example.roam.core.data.export.ZipJournalExporter
import com.example.roam.core.data.export.ZipJournalImporter
import com.example.roam.core.domain.export.ImportConflictPolicy
import com.example.roam.core.domain.model.EntryTag
import com.example.roam.core.domain.model.IdGenerator
import com.example.roam.platform.filesystem.FileStorage
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Failure, cancellation and conflict paths of export and import: nothing half-done may remain. */
class ArchiveReliabilityTest {
    private val root = createTempDirectory("roam-archive-test").toFile()
    private var nextId = 0
    private val ids = IdGenerator { "gen-${nextId++}" }
    private var now = 1_700_000_000_000
    private val clock = object : Clock { override fun now() = Instant.fromEpochMilliseconds(now) }

    /** Like the real storages, every operation hops dispatcher and so fails in a cancelled coroutine. */
    private open inner class DiskStorage : FileStorage {
        override suspend fun write(relativePath: String, bytes: ByteArray) = withContext(Dispatchers.IO) {
            File(root, relativePath).apply { parentFile?.mkdirs() }.writeBytes(bytes)
        }
        override suspend fun read(relativePath: String) =
            withContext(Dispatchers.IO) { File(root, relativePath).takeIf { it.exists() }?.readBytes() }
        override suspend fun exists(relativePath: String) = File(root, relativePath).exists()
        override suspend fun delete(relativePath: String) =
            withContext(Dispatchers.IO) { File(root, relativePath).delete() }
        override suspend fun importUnique(sourceUri: String, directory: String, extension: String) = ""
        override fun absolutePath(relativePath: String): String = File(root, relativePath).absolutePath
        override suspend fun directorySize(relativeDirectory: String) = 0L
    }

    @AfterTest
    fun tearDown() = root.deleteRecursively().let {}

    private fun importer(journal: TestJournal, storage: FileStorage = DiskStorage()) =
        ZipJournalImporter(journal.database, storage, ids, Dispatchers.Unconfined)

    private fun exporter(journal: TestJournal, storage: FileStorage = DiskStorage()) = ZipJournalExporter(
        journal.entries, journal.collections, journal.tags, journal.attachments,
        storage, AppInfo("1.0"), clock, Dispatchers.Unconfined,
    )

    private suspend fun export(journal: TestJournal) = File(root, exporter(journal).export().archiveRelativePath).absolutePath

    private fun mediaFiles() = File(root, "media").listFiles().orEmpty().map { it.name }.sorted()
    private fun archives() = File(root, "export").listFiles().orEmpty().map { it.name }.sorted()

    private suspend fun TestJournal.addPhoto(id: String, entryId: String, order: Int = 0) {
        File(root, "media/$id.jpg").apply { parentFile.mkdirs() }.writeBytes(byteArrayOf(1, 2, 3))
        attachments.add(listOf(attachment(id, entryId, order)))
    }

    private fun zip(journalJson: String, vararg media: Pair<String, ByteArray>): String {
        val manifest = """{"format":"roam-journal-export","schemaVersion":1,"exportedAt":1,"appVersion":"1.0","entryCount":0,"mediaCount":0}"""
        val file = File(root, "custom-${nextId++}.zip")
        ZipOutputStream(file.outputStream()).use { out ->
            (listOf("manifest.json" to manifest.toByteArray(), "journal.json" to journalJson.toByteArray()) + media).forEach { (name, bytes) ->
                out.putNextEntry(ZipEntry(name)); out.write(bytes); out.closeEntry()
            }
        }
        return file.absolutePath
    }

    private fun entryJson(id: String, attachments: String = "") =
        """{"id":"$id","title":"$id","type":"NOTE","content":null,"collectionId":null,"sourceUrl":null,"locationName":null,"createdAt":1,"updatedAt":1,"isPinned":false,"attachments":[$attachments]}"""

    private fun attachmentJson(id: String, mediaPath: String) =
        """{"id":"$id","mediaPath":"$mediaPath","mimeType":"image/jpeg","caption":null,"sortOrder":0,"createdAt":1,"available":true}"""

    @Test
    fun `a collection whose cover photo is missing still imports, without a cover`() = journalTest { source ->
        source.collections.create(collection("trip"))
        source.entries.create(entry("e1", collectionId = "trip"))
        source.attachments.add(listOf(attachment("gone", "e1"))) // a row whose file no longer exists
        source.collections.update(collection("trip", cover = "gone"))
        val archive = export(source)

        journalTest2 { target ->
            val result = importer(target).import(archive, ImportConflictPolicy.ImportAsNew)
            assertEquals(1, result.importedEntries)
            assertNull(assertNotNull(target.collections.getById("trip")).coverAttachmentId)
        }
    }

    @Test
    fun `skipping duplicates does not duplicate collections either`() = journalTest { journal ->
        journal.collections.create(collection("trip", "Lisbon"))
        journal.entries.create(entry("e1", collectionId = "trip"))
        journal.entries.create(entry("e2", collectionId = "trip"))
        val archive = export(journal)
        // e2 comes back under its own id, and must land in the collection that is still here.
        journal.driver.execute(null, "DELETE FROM journal_entry WHERE id = 'e2'", 0)

        val result = importer(journal).import(archive, ImportConflictPolicy.KeepExisting)

        assertEquals(1 to 1, result.importedEntries to result.skippedEntries)
        assertEquals(0, result.importedCollections)
        assertEquals(listOf("trip"), journal.collections.observeAll().first().map { it.id })
        assertEquals("trip", journal.entries.getById("e2")?.collectionId)
    }

    @Test
    fun `tags repeated in an archive are merged`() = journalTest { journal ->
        val archive = zip(
            """{"entries":[${entryJson("e1")},${entryJson("e2")}],"collections":[],
               "tags":[{"id":"t1","name":"Food","normalizedName":"food"},{"id":"t2","name":"food","normalizedName":"food"}],
               "entryTags":[{"entryId":"e1","tagId":"t1"},{"entryId":"e2","tagId":"t2"}]}""",
        )
        importer(journal).import(archive, ImportConflictPolicy.ImportAsNew)
        assertEquals(listOf("t1"), journal.tags.observeAll().first().map { it.id })
        assertEquals(listOf("t1"), journal.tags.observeForEntry("e2").first().map { it.id })
    }

    @Test
    fun `attachments sharing one archive file each get their own copy`() = journalTest { journal ->
        val archive = zip(
            """{"entries":[${entryJson("e1", attachmentJson("a1", "media/x.jpg"))},${entryJson("e2", attachmentJson("a2", "media/x.jpg"))}],
               "collections":[],"tags":[],"entryTags":[]}""",
            "media/x.jpg" to byteArrayOf(1, 2),
        )
        importer(journal).import(archive, ImportConflictPolicy.ImportAsNew)
        // Otherwise removing one photo would delete the file the other still shows.
        val paths = listOf("e1", "e2").map { journal.attachments.getForEntry(it).single().localPath }
        assertEquals(2, paths.toSet().size)
        assertEquals(2, mediaFiles().size)
    }

    @Test
    fun `a write that fails part way leaves no partial file`() = journalTest { source ->
        source.entries.create(entry("e1"))
        source.addPhoto("p1", "e1", 0)
        source.addPhoto("p2", "e1", 1)
        val archive = export(source)
        val before = mediaFiles()

        journalTest2 { target ->
            var writes = 0
            val fullDisk = object : DiskStorage() {
                override suspend fun write(relativePath: String, bytes: ByteArray) {
                    super.write(relativePath, bytes.copyOf(1))
                    if (++writes == 2) throw IOException("No space left on device")
                }
            }
            assertFailsWith<IOException> { importer(target, fullDisk).import(archive, ImportConflictPolicy.ImportAsNew) }
            assertEquals(before, mediaFiles())
            assertEquals(0, target.entries.count())
        }
    }

    @Test
    fun `cancelling an import removes the media it had copied`() = journalTest { source ->
        source.entries.create(entry("e1"))
        source.addPhoto("p1", "e1", 0)
        source.addPhoto("p2", "e1", 1)
        val archive = export(source)
        val before = mediaFiles()

        journalTest2 { target ->
            val reachedSecond = CompletableDeferred<Unit>()
            var writes = 0
            val slow = object : DiskStorage() {
                override suspend fun write(relativePath: String, bytes: ByteArray) {
                    if (++writes == 2) { reachedSecond.complete(Unit); awaitCancellation() }
                    super.write(relativePath, bytes)
                }
            }
            val job = launch { importer(target, slow).import(archive, ImportConflictPolicy.ImportAsNew) }
            reachedSecond.await()
            job.cancelAndJoin()
            assertEquals(before, mediaFiles())
            assertEquals(0, target.entries.count())
        }
    }

    @Test
    fun `a failed export leaves no partial archive`() = journalTest { journal ->
        journal.entries.create(entry("e1"))
        journal.addPhoto("p1", "e1")
        val reached = CompletableDeferred<Unit>()
        val stuck = object : DiskStorage() {
            override suspend fun read(relativePath: String): ByteArray? { reached.complete(Unit); awaitCancellation() }
        }
        val job = launch { exporter(journal, stuck).export() }
        reached.await()
        job.cancelAndJoin()
        assertEquals(emptyList(), archives())
    }

    @Test
    fun `each export replaces the previous archive instead of piling up`() = journalTest { journal ->
        journal.entries.create(entry("e1"))
        export(journal)
        now += 1_000
        export(journal)
        assertEquals(listOf("Roam-Export-$now.zip"), archives())
    }

    @Test
    fun `tagged entries round trip with every relationship`() = journalTest { source ->
        source.collections.create(collection("trip", "Lisbon"))
        source.entries.create(entry("e1", title = "Tide", content = text("Low at six"), collectionId = "trip", isPinned = true))
        source.addPhoto("p2", "e1", 1)
        source.addPhoto("p1", "e1", 0)
        source.collections.update(collection("trip", "Lisbon", cover = "p2"))
        source.tags.addToEntry(EntryTag("e1", source.tags.getOrCreate(tag("t1", "Slow Travel")).id))
        val archive = export(source)

        journalTest2 { target ->
            importer(target).import(archive, ImportConflictPolicy.ImportAsNew)
            assertEquals(source.entries.getById("e1"), target.entries.getById("e1"))
            assertEquals(source.collections.observeAll().first(), target.collections.observeAll().first())
            assertEquals(source.tags.observeForEntry("e1").first(), target.tags.observeForEntry("e1").first())
            val restored = target.attachments.getForEntry("e1")
            assertEquals(listOf("p1", "p2"), restored.map { it.id })
            assertTrue(restored.all { File(root, it.localPath).readBytes().contentEquals(byteArrayOf(1, 2, 3)) })
        }
    }
}
