package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.export.ImportConflictPolicy
import com.example.roam.core.domain.export.ImportInspection
import com.example.roam.core.domain.export.ImportResult
import com.example.roam.core.domain.export.JournalImporter

/** Validates an archive and reports what it contains, without touching the journal. */
class InspectImport(private val importer: JournalImporter) {
    suspend operator fun invoke(archivePath: String): ImportInspection = importer.inspect(archivePath)
}

/** Restores a validated archive into the journal under the chosen [policy]. */
class ImportJournal(private val importer: JournalImporter) {
    suspend operator fun invoke(archivePath: String, policy: ImportConflictPolicy): ImportResult =
        importer.import(archivePath, policy)
}
