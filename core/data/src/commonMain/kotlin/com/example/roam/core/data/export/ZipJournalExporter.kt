package com.example.roam.core.data.export

import com.example.roam.core.common.AppInfo
import com.example.roam.core.domain.export.ExportResult
import com.example.roam.core.domain.export.JournalExporter
import com.example.roam.core.domain.model.Attachment
import com.example.roam.core.domain.model.Collection
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.repository.AttachmentRepository
import com.example.roam.core.domain.repository.CollectionRepository
import com.example.roam.core.domain.repository.JournalEntryRepository
import com.example.roam.core.domain.repository.TagRepository
import com.example.roam.core.domain.richtext.RichTextCodec
import com.example.roam.core.domain.richtext.RichTextDecodeResult
import com.example.roam.core.domain.richtext.toMarkdown
import com.example.roam.platform.filesystem.FileStorage
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.buffer

private const val EXPORT_DIRECTORY = "export"

/**
 * Builds the export archive by streaming it to a file in app storage: media files are copied one at
 * a time, so the whole journal and all its images are never held in memory together. The archive is
 * self-contained and uses only relative paths — no device paths leak into it.
 *
 * Only the latest archive is kept: it has to outlive this call because the share UI reads it later,
 * so each export clears the one before. An export that fails or is cancelled leaves nothing behind.
 */
internal class ZipJournalExporter(
    private val entries: JournalEntryRepository,
    private val collections: CollectionRepository,
    private val tags: TagRepository,
    private val attachments: AttachmentRepository,
    private val fileStorage: FileStorage,
    private val appInfo: AppInfo,
    private val clock: Clock,
    private val context: CoroutineContext,
    private val fileSystem: FileSystem = FileSystem.SYSTEM,
) : JournalExporter {
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true // the manifest must carry format and schemaVersion
    }

    override suspend fun export(): ExportResult = withContext(context) {
        val now = clock.now().toEpochMilliseconds()
        val allEntries = entries.observeAll().first() // non-deleted, newest first
        val allCollections = collections.observeAll().first()
        val allTags = tags.observeAll().first()

        val relativePath = "$EXPORT_DIRECTORY/Roam-Export-$now.zip"
        val archivePath = fileStorage.absolutePath(relativePath).toPath()
        archivePath.parent?.let { directory ->
            fileSystem.createDirectories(directory)
            fileSystem.list(directory).forEach { fileSystem.delete(it) }
        }

        val missingMedia = mutableListOf<String>()
        val entryTags = mutableListOf<ExportEntryTag>()
        var mediaCount = 0

        val sink = fileSystem.sink(archivePath).buffer()
        var isComplete = false
        try {
            val zip = ZipArchive(sink)

            // Media first, one file at a time; record which attachments were readable.
            val exportEntries = allEntries.map { entry ->
                val entryAttachments = attachments.getForEntry(entry.id).map { attachment ->
                    val mediaPath = "media/image-${attachment.id}.${attachment.extension()}"
                    val bytes = readOrNull(attachment.localPath)
                    if (bytes == null) {
                        missingMedia += mediaPath
                    } else {
                        zip.put(mediaPath, bytes)
                        mediaCount++
                    }
                    attachment.toExport(mediaPath, available = bytes != null)
                }
                entry.tags().forEach { tagId -> entryTags += ExportEntryTag(entry.id, tagId) }
                entry.toExport(entryAttachments)
            }

            val data = JournalExportData(
                entries = exportEntries,
                collections = allCollections.map { it.toExport() },
                tags = allTags.map { ExportTag(it.id, it.name, it.normalizedName) },
                entryTags = entryTags,
            )
            val manifest = ExportManifest(
                exportedAt = now,
                appVersion = appInfo.version,
                entryCount = allEntries.size,
                mediaCount = mediaCount,
            )

            zip.put("manifest.json", json.encodeToString(manifest).encodeToByteArray())
            zip.put("journal.json", json.encodeToString(data).encodeToByteArray())
            allEntries.zip(exportEntries).forEach { (entry, exported) ->
                zip.put("entries/entry-${entry.id}.md", markdown(entry, exported).encodeToByteArray())
            }
            zip.finish()
            sink.close() // flushes, so a full disk is reported here rather than hidden below
            isComplete = true
        } finally {
            if (!isComplete) {
                runCatching { sink.close() }
                runCatching { fileSystem.delete(archivePath) }
            }
        }

        ExportResult(relativePath, allEntries.size, mediaCount, missingMedia)
    }

    private suspend fun readOrNull(path: String): ByteArray? = try {
        fileStorage.read(path)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private suspend fun JournalEntry.tags(): List<String> =
        tags.observeForEntry(id).first().map { it.id }

    private fun JournalEntry.toExport(attachments: List<ExportAttachment>) = ExportEntry(
        id = id, title = title, type = type.name, content = content, collectionId = collectionId,
        sourceUrl = sourceUrl, locationName = locationName, createdAt = createdAt, updatedAt = updatedAt,
        isPinned = isPinned, attachments = attachments,
    )

    private fun Attachment.toExport(mediaPath: String, available: Boolean) = ExportAttachment(
        id = id, mediaPath = mediaPath, mimeType = mimeType, caption = caption,
        sortOrder = sortOrder, createdAt = createdAt, available = available,
    )

    private fun Collection.toExport() =
        ExportCollection(id, name, description, coverAttachmentId, createdAt, updatedAt)

    private fun Attachment.extension(): String =
        when (mimeType.lowercase()) {
            "image/png" -> "png"; "image/gif" -> "gif"; "image/webp" -> "webp"; "image/heic", "image/heif" -> "heic"
            "image/bmp" -> "bmp"; "image/tiff" -> "tiff"
            else -> "jpg"
        }

    /** A readable Markdown rendering of one entry, with metadata, body, and relative image links. */
    private fun markdown(entry: JournalEntry, exported: ExportEntry): String = buildString {
        appendLine("# ${entry.title ?: "Untitled"}")
        appendLine()
        val meta = buildList {
            add("Type: ${entry.type.name.lowercase().replaceFirstChar { it.uppercase() }}")
            add("Created: ${entry.createdAt}")
            add("Updated: ${entry.updatedAt}")
            if (entry.isPinned) add("Pinned")
            entry.collectionId?.let { add("Collection: $it") }
            entry.sourceUrl?.let { add("Source: $it") }
        }
        appendLine(meta.joinToString("  \n"))
        appendLine()

        when (val decoded = entry.content?.let(RichTextCodec::decode)) {
            is RichTextDecodeResult.Success -> {
                appendLine(decoded.document.toMarkdown())
                appendLine()
            }
            is RichTextDecodeResult.UnsupportedVersion ->
                appendLine("_This entry's text was written by a newer version of Roam; see journal.json for its full content._\n")
            RichTextDecodeResult.Malformed ->
                appendLine("_This entry's text could not be read; see journal.json for its stored content._\n")
            null -> Unit
        }

        if (exported.attachments.isNotEmpty()) {
            appendLine("## Photographs")
            appendLine()
            exported.attachments.forEach { attachment ->
                val caption = attachment.caption ?: "Photograph"
                if (attachment.available) {
                    appendLine("![$caption](../${attachment.mediaPath})")
                } else {
                    appendLine("_$caption (file unavailable)_")
                }
                appendLine()
            }
        }
    }
}
