package com.example.roam.platform.media

import org.koin.core.module.Module

/**
 * Lets the user pick a ZIP archive to import. The implementation copies the chosen file into
 * app-controlled storage and returns a local absolute path the importer can read, or null if the
 * user cancelled.
 */
interface ArchivePicker {
    suspend fun pickArchive(): String?
}

expect val archivePickerModule: Module
