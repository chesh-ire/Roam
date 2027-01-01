package com.example.roam.core.data.export

import com.example.roam.core.data.mapper.toRow
import com.example.roam.core.database.RoamDatabase
import com.example.roam.core.domain.export.ImportConflictPolicy
import com.example.roam.core.domain.export.ImportError
import com.example.roam.core.domain.export.ImportInspection
import com.example.roam.core.domain.export.ImportPreview
import com.example.roam.core.domain.export.ImportResult
import com.example.roam.core.domain.export.JournalImporter
import com.example.roam.core.domain.model.Attachment
import com.example.roam.core.domain.model.Collection
import com.example.roam.core.domain.model.EntryType
import com.example.roam.core.domain.model.IdGenerator
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.platform.filesystem.FileStorage
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.buffer
import okio.openZip

private const val MANIFEST = "manifest.json"
private const val JOURNAL = "journal.json"
private const val IMPORT_MEDIA_DIRECTORY = "media"

/**
 * Validates and restores an exported archive. Validation runs before any write; media is written to
 * fresh unique paths (never overwriting existing files) and only referenced once the single database
 * transaction commits. If anything fails, the transaction rolls back and the media written for this
 * import is deleted, leaving existing data untouched.
 */
internal class ZipJournalImporter(
    private val database: RoamDatabase,
    private val fileStorage: FileStorage,
    private val ids: IdGenerator,
    private val context: CoroutineContext,
    private val fileSystem: FileSystem = FileSystem.SYSTEM,
) : JournalImporter {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun inspect(archivePath: String): ImportInspection = withContext(context) {
        val read = readArchive(archivePath) ?: return@withContext ImportInspection.Invalid(ImportError.NotAnArchive)
        when (read) {
            is ArchiveError -> ImportInspection.Invalid(read.error)
            is Archive -> {
                val attachments = read.data.entries.flatMap { it.attachments }
                if (attachments.any { !isSafeMediaPath(it.mediaPath) }) {
                    return@withContext ImportInspection.Invalid(ImportError.UnsafePaths)
                }
                // Ids are primary keys: a repeated one could only fail later, part way through.
                if (!read.data.hasUniqueIds()) return@withContext ImportInspection.Invalid(ImportError.Malformed)
                val zip = fileSystem.openZip(archivePath.toPath())
                val missing = attachments.filterNot { zip.exists(it.mediaPath.toPath()) }.map { it.mediaPath }
                ImportInspection.Valid(
                    ImportPreview(
                        entryCount = read.data.entries.size,
                        attachmentCount = attachments.size,
                        collectionCount = read.data.collections.size,
                        tagCount = read.data.tags.size,
                        exportedAt = read.manifest.exportedAt,
                        appVersion = read.manifest.appVersion,
                        missingMedia = missing,
                    ),
                )
            }
        }
    }

    override suspend fun import(archivePath: String, policy: ImportConflictPolicy): ImportResult =
        withContext(context) {
            val read = readArchive(archivePath)
            require(read is Archive) { "Archive must be validated before import" }
            val data = read.data
            val attachments = data.entries.flatMap { it.attachments }
            require(attachments.all { isSafeMediaPath(it.mediaPath) }) { "Unsafe media path" }

            val zip = fileSystem.openZip(archivePath.toPath())
            val existingEntryIds = database.journalEntryQueries.selectAllIds().executeAsList().toSet()
            val existingCollectionIds = database.collectionQueries.selectAllIds().executeAsList().toSet()
            val existingAttachmentIds = database.attachmentQueries.selectAllIds().executeAsList().toSet()
            val existingTags = database.tagQueries.selectAll().executeAsList()
            val localTagIdByNormalized = existingTags.associate { it.normalized_name to it.id }
            val existingTagIds = existingTags.map { it.id }.toSet()

            // Decide which entries to import, and build id remaps that keep relationships correct.
            val plan = Plan(policy, existingEntryIds, existingCollectionIds, existingAttachmentIds, existingTagIds, localTagIdByNormalized, data)

            // Stage media to fresh permanent paths; track what we wrote so we can undo on failure.
            val writtenMedia = mutableListOf<String>()
            var missingMedia = 0
            try {
                // One file per attachment, even if the archive shares one, because removing an
                // attachment deletes its file. Entries being skipped do not need theirs at all.
                val mediaPaths = HashMap<String, String>() // attachment id -> new relative path, if present
                for ((attachment, archiveMedia) in plan.attachmentsToImport) {
                    val source = archiveMedia.toPath()
                    val bytes = if (zip.exists(source)) zip.readAllBytes(source) else null
                    if (bytes == null || bytes.isEmpty()) { // absent or corrupt: the entry comes in without it
                        missingMedia++
                        continue
                    }
                    val relativePath = "$IMPORT_MEDIA_DIRECTORY/${ids.newId()}.${mediaExtension(archiveMedia)}"
                    writtenMedia += relativePath // before writing: a write can fail part way through
                    fileStorage.write(relativePath, bytes)
                    mediaPaths[attachment.id] = relativePath
                }

                database.transactionWithResult {
                    // Collections first (cover cleared), then entries, attachments, covers, tags, links.
                    plan.collectionsToImport.forEach { collection ->
                        database.collectionQueries.insert(collection.copy(coverAttachmentId = null).toRow())
                    }
                    plan.entriesToImport.forEach { entry -> database.journalEntryQueries.insert(entry.toRow()) }
                    plan.attachmentsToImport.forEach { (attachment, _) ->
                        val stored = mediaPaths[attachment.id] ?: return@forEach // media absent -> skip the file row
                        database.attachmentQueries.insert(attachment.copy(localPath = stored).toRow())
                    }
                    plan.collectionsToImport.forEach { collection ->
                        collection.coverAttachmentId?.let { cover ->
                            if (cover in mediaPaths) { // a cover whose photo was missing has no row to refer to
                                database.collectionQueries.update(
                                    name = collection.name, description = collection.description,
                                    coverAttachmentId = cover, createdAt = collection.createdAt,
                                    updatedAt = collection.updatedAt, id = collection.id,
                                )
                            }
                        }
                    }
                    plan.tagsToInsert.forEach { tag ->
                        database.tagQueries.insertOrIgnore(tag.id, tag.name, tag.normalizedName)
                    }
                    plan.entryTagsToImport.forEach { (entryId, tagId) ->
                        database.entryTagQueries.insertOrIgnore(entryId, tagId)
                    }
                }

                ImportResult(
                    importedEntries = plan.entriesToImport.size,
                    skippedEntries = plan.skippedEntries,
                    importedCollections = plan.collectionsToImport.size,
                    importedTags = plan.tagsToInsert.size,
                    importedMedia = mediaPaths.size,
                    missingMedia = missingMedia,
                )
            } catch (e: Exception) { // including cancellation
                cleanUp(writtenMedia) // database changes already rolled back by the failed transaction
                throw e
            }
        }

    /** Runs even when the import was cancelled, where a suspending delete would otherwise not. */
    private suspend fun cleanUp(writtenMedia: List<String>) = withContext(NonCancellable) {
        writtenMedia.forEach { runCatching { fileStorage.delete(it) } }
    }

    private fun mediaExtension(path: String): String =
        path.substringAfterLast('/').substringAfterLast('.', "").filter { it.isLetterOrDigit() }.ifEmpty { "jpg" }

    private fun JournalExportData.hasUniqueIds(): Boolean = listOf(
        entries.map { it.id }, entries.flatMap { it.attachments }.map { it.id }, collections.map { it.id }, tags.map { it.id },
    ).all { ids -> ids.size == ids.toSet().size }

    private fun FileSystem.readAllBytes(path: okio.Path): ByteArray {
        val source = source(path).buffer()
        return try { source.readByteArray() } finally { source.close() }
    }

    private fun FileSystem.readText(path: okio.Path): String {
        val source = source(path).buffer()
        return try { source.readUtf8() } finally { source.close() }
    }

    // --- Archive reading & validation ---

    private sealed interface ReadResult
    private class ArchiveError(val error: ImportError) : ReadResult
    private class Archive(val manifest: ExportManifest, val data: JournalExportData) : ReadResult

    private fun readArchive(archivePath: String): ReadResult? {
        val zip = try {
            fileSystem.openZip(archivePath.toPath())
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return null // not a zip
        }
        if (!zip.exists(MANIFEST.toPath())) return ArchiveError(ImportError.MissingManifest)
        if (!zip.exists(JOURNAL.toPath())) return ArchiveError(ImportError.MissingJournal)
        val manifest = try {
            json.decodeFromString<ExportManifest>(zip.readText(MANIFEST.toPath()))
        } catch (_: Exception) {
            return ArchiveError(ImportError.Malformed)
        }
        if (manifest.format != EXPORT_FORMAT) return ArchiveError(ImportError.UnknownFormat)
        if (manifest.schemaVersion > EXPORT_SCHEMA_VERSION) return ArchiveError(ImportError.UnsupportedVersion)
        val data = try {
            json.decodeFromString<JournalExportData>(zip.readText(JOURNAL.toPath()))
        } catch (_: Exception) {
            return ArchiveError(ImportError.Malformed)
        }
        return Archive(manifest, data)
    }

    private fun isSafeMediaPath(path: String): Boolean =
        path.isNotBlank() && !path.startsWith("/") && "\\" !in path && !path.split("/").contains("..")

    /** Works out the final ids and rows to insert, keeping relationships consistent after remapping. */
    private inner class Plan(
        policy: ImportConflictPolicy,
        existingEntryIds: Set<String>,
        existingCollectionIds: Set<String>,
        existingAttachmentIds: Set<String>,
        existingTagIds: Set<String>,
        localTagIdByNormalized: Map<String, String>,
        data: JournalExportData,
    ) {
        val collectionsToImport = mutableListOf<Collection>()
        val entriesToImport = mutableListOf<JournalEntry>()
        val attachmentsToImport = mutableListOf<Pair<Attachment, String>>() // domain attachment + archive media path
        val tagsToInsert = mutableListOf<TagInsert>()
        val entryTagsToImport = mutableListOf<Pair<String, String>>()
        var skippedEntries = 0

        init {
            val taken = HashSet(existingCollectionIds + existingEntryIds + existingAttachmentIds)
            fun freshId(current: String): String {
                if (current !in taken) { taken += current; return current }
                var candidate = ids.newId()
                while (candidate in taken) candidate = ids.newId()
                taken += candidate
                return candidate
            }

            // Collections: never overwrite an existing id. When skipping duplicates the local collection
            // stands in for the archived one; otherwise regenerate the id if it clashes.
            val collectionIdRemap = HashMap<String, String>()
            data.collections.forEach { collection ->
                if (policy == ImportConflictPolicy.KeepExisting && collection.id in existingCollectionIds) {
                    collectionIdRemap[collection.id] = collection.id
                    return@forEach
                }
                val newId = freshId(collection.id)
                collectionIdRemap[collection.id] = newId
                collectionsToImport += Collection(
                    id = newId, name = collection.name, description = collection.description,
                    coverAttachmentId = collection.coverAttachmentId, // remapped below once attachment ids are known
                    createdAt = collection.createdAt, updatedAt = collection.updatedAt,
                )
            }

            // Tags: reuse a local tag with the same normalized name; otherwise insert (fresh id if clashing).
            val tagIdRemap = HashMap<String, String>()
            val takenTagIds = HashSet(existingTagIds)
            val tagIdByNormalized = HashMap(localTagIdByNormalized)
            data.tags.forEach { tag ->
                val local = tagIdByNormalized[tag.normalizedName]
                if (local != null) {
                    tagIdRemap[tag.id] = local
                } else {
                    var newId = tag.id
                    while (newId in takenTagIds) newId = ids.newId()
                    takenTagIds += newId
                    tagIdRemap[tag.id] = newId
                    tagIdByNormalized[tag.normalizedName] = newId
                    tagsToInsert += TagInsert(newId, tag.name, tag.normalizedName)
                }
            }

            val entryIdRemap = HashMap<String, String>()
            val attachmentIdRemap = HashMap<String, String>()
            data.entries.forEach { entry ->
                val conflict = entry.id in existingEntryIds
                if (conflict && policy == ImportConflictPolicy.KeepExisting) {
                    skippedEntries++
                    return@forEach
                }
                val newEntryId = if (conflict) freshId(entry.id) else entry.id.also { taken += it }
                entryIdRemap[entry.id] = newEntryId
                entriesToImport += JournalEntry(
                    id = newEntryId, title = entry.title, content = entry.content,
                    type = EntryType.entries.find { it.name == entry.type } ?: EntryType.NOTE,
                    collectionId = entry.collectionId?.let { collectionIdRemap[it] },
                    sourceUrl = entry.sourceUrl, locationName = entry.locationName,
                    createdAt = entry.createdAt, updatedAt = entry.updatedAt, isPinned = entry.isPinned,
                )
                entry.attachments.forEach { attachment ->
                    val newAttId = freshId(attachment.id)
                    attachmentIdRemap[attachment.id] = newAttId
                    attachmentsToImport += Attachment(
                        id = newAttId, entryId = newEntryId, localPath = "", mimeType = attachment.mimeType,
                        caption = attachment.caption, sortOrder = attachment.sortOrder, createdAt = attachment.createdAt,
                    ) to attachment.mediaPath
                }
            }

            // Fix up collection covers with the remapped attachment ids.
            for (index in collectionsToImport.indices) {
                val collection = collectionsToImport[index]
                collectionsToImport[index] = collection.copy(coverAttachmentId = collection.coverAttachmentId?.let { attachmentIdRemap[it] })
            }

            // Entry-tag links, with both ends remapped; drop any that lost their entry (skipped).
            data.entryTags.forEach { link ->
                val entryId = entryIdRemap[link.entryId] ?: return@forEach
                val tagId = tagIdRemap[link.tagId] ?: return@forEach
                entryTagsToImport += entryId to tagId
            }
        }
    }

    private class TagInsert(val id: String, val name: String, val normalizedName: String)
}
