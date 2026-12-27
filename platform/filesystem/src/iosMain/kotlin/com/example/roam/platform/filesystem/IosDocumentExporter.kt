package com.example.roam.platform.filesystem

import platform.Foundation.NSURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication

/** Presents the native iOS share sheet for the archive file. */
internal class IosDocumentExporter : DocumentExporter {
    override suspend fun share(absolutePath: String, suggestedName: String, mimeType: String): ExportOutcome {
        val controller = topViewController() ?: return ExportOutcome.Unavailable
        val url = NSURL.fileURLWithPath(absolutePath)
        val activity = UIActivityViewController(activityItems = listOf(url), applicationActivities = null)
        controller.presentViewController(activity, animated = true, completion = null)
        return ExportOutcome.Shared
    }

    private fun topViewController() =
        UIApplication.sharedApplication.keyWindow?.rootViewController?.let { root ->
            var controller = root
            while (controller.presentedViewController != null) controller = controller.presentedViewController!!
            controller
        }
}
