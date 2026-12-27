package com.example.roam.core.data.export

import kotlinx.serialization.Serializable

internal const val EXPORT_FORMAT = "roam-journal-export"
internal const val EXPORT_SCHEMA_VERSION = 1

@Serializable
internal data class ExportManifest(
    val format: String = EXPORT_FORMAT,
    val schemaVersion: Int = EXPORT_SCHEMA_VERSION,
    val exportedAt: Long,
    val appVersion: String,
    val entryCount: Int,
    val mediaCount: Int,
)

@Serializable
internal data class JournalExportData(
    val entries: List<ExportEntry>,
    val collections: List<ExportCollection>,
    val tags: List<ExportTag>,
    val entryTags: List<ExportEntryTag>,
)

/** [content] is the complete rich-text JSON, preserved verbatim so it round-trips exactly. */
@Serializable
internal data class ExportEntry(
    val id: String,
    val title: String?,
    val type: String,
    val content: String?,
    val collectionId: String?,
    val sourceUrl: String?,
    val locationName: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val isPinned: Boolean,
    val attachments: List<ExportAttachment>,
)

@Serializable
internal data class ExportAttachment(
    val id: String,
    val mediaPath: String,
    val mimeType: String,
    val caption: String?,
    val sortOrder: Int,
    val createdAt: Long,
    val available: Boolean,
)

@Serializable
internal data class ExportCollection(
    val id: String,
    val name: String,
    val description: String?,
    val coverAttachmentId: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
internal data class ExportTag(val id: String, val name: String, val normalizedName: String)

@Serializable
internal data class ExportEntryTag(val entryId: String, val tagId: String)
