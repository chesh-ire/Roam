package com.example.roam.core.domain.export

/** How to import entries whose id already exists locally. */
enum class ImportConflictPolicy {
    /** Keep the local entry and skip the conflicting imported one. */
    KeepExisting,

    /** Import the conflicting entry under a newly generated id, remapping its relationships. */
    ImportAsNew,
}

/** Why an archive cannot be imported. The UI turns each into an actionable message. */
enum class ImportError {
    NotAnArchive,
    MissingManifest,
    MissingJournal,
    UnknownFormat,
    UnsupportedVersion,
    Malformed,
    UnsafePaths,
    Unreadable,
}

/** What a valid archive contains, shown before the user commits. */
data class ImportPreview(
    val entryCount: Int,
    val attachmentCount: Int,
    val collectionCount: Int,
    val tagCount: Int,
    val exportedAt: Long?,
    val appVersion: String?,
    /** Media referenced by the archive but not present in it; these attachments import without a file. */
    val missingMedia: List<String>,
)

sealed interface ImportInspection {
    data class Valid(val preview: ImportPreview) : ImportInspection
    data class Invalid(val error: ImportError) : ImportInspection
}

/** What an import actually did. */
data class ImportResult(
    val importedEntries: Int,
    val skippedEntries: Int,
    val importedCollections: Int,
    val importedTags: Int,
    val importedMedia: Int,
    val missingMedia: Int,
)

/**
 * Validates and restores a previously exported Roam archive. The archive is validated before any
 * database write, media is staged and only referenced once the transaction commits, and a failure
 * rolls back the database and removes any media copied for this import. Existing data is never
 * modified or deleted.
 */
interface JournalImporter {
    /** Validates [archivePath] and returns a preview, without changing anything. */
    suspend fun inspect(archivePath: String): ImportInspection

    /** Restores the archive under [policy]. Throws only on an unexpected failure (after rollback). */
    suspend fun import(archivePath: String, policy: ImportConflictPolicy): ImportResult
}
