package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.export.ExportResult
import com.example.roam.core.domain.export.JournalExporter

/** Exports the journal to a ZIP archive. Heavy work runs off the main thread in the implementation. */
class ExportJournal(private val exporter: JournalExporter) {
    suspend operator fun invoke(): ExportResult = exporter.export()
}
