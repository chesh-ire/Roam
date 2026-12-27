package com.example.roam.platform.filesystem

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/** Shares the archive with an Android chooser, via the app's FileProvider, with no extra permission. */
internal class AndroidDocumentExporter(private val context: Context) : DocumentExporter {
    override suspend fun share(absolutePath: String, suggestedName: String, mimeType: String): ExportOutcome {
        val file = File(absolutePath)
        if (!file.exists()) return ExportOutcome.Unavailable
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, suggestedName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, "Export journal").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(chooser)
            ExportOutcome.Shared
        } catch (_: Exception) {
            ExportOutcome.Unavailable
        }
    }
}
