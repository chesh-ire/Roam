package com.example.roam.core.domain.export

/**
 * Writes the whole journal to a portable ZIP archive in app storage and returns where it landed.
 * Implemented in the data layer; the UI reaches it through [com.example.roam.core.domain.usecase.ExportJournal].
 */
interface JournalExporter {
    suspend fun export(): ExportResult
}

/**
 * @property archiveRelativePath the archive's path relative to app storage, for the platform saver.
 * @property missingMedia relative media paths whose files could not be read; their metadata is still
 * exported, but their bytes are not in the archive.
 */
data class ExportResult(
    val archiveRelativePath: String,
    val entryCount: Int,
    val mediaCount: Int,
    val missingMedia: List<String>,
) {
    val isEmpty: Boolean get() = entryCount == 0
}
