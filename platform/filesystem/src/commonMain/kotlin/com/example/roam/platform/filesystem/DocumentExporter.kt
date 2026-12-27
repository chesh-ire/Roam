package com.example.roam.platform.filesystem

import org.koin.core.module.Module

/** The outcome of offering a file to the platform's save/share UI. */
enum class ExportOutcome { Shared, Cancelled, Unavailable }

/**
 * Hands a file already written to app storage to the platform's native save or share UI, so the
 * user can keep it wherever they like. Kept out of common business logic.
 */
interface DocumentExporter {
    suspend fun share(absolutePath: String, suggestedName: String, mimeType: String): ExportOutcome
}

expect val documentExporterModule: Module
