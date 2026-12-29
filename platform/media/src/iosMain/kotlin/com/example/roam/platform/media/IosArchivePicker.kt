package com.example.roam.platform.media

import kotlin.coroutines.resume
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UniformTypeIdentifiers.UTTypeZIP
import platform.darwin.NSObject

/** Presents the iOS document picker for a ZIP and copies the choice into the app's temporary dir. */
@OptIn(ExperimentalForeignApi::class)
internal class IosArchivePicker : ArchivePicker {
    override suspend fun pickArchive(): String? = suspendCancellableCoroutine { continuation ->
        val host = UIApplication.sharedApplication.keyWindow?.rootViewController
        if (host == null) {
            continuation.resume(null)
            return@suspendCancellableCoroutine
        }
        val picker = UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeZIP))
        val delegate = object : NSObject(), UIDocumentPickerDelegateProtocol {
            override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
                val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
                if (continuation.isActive) continuation.resume(url?.let { copyToTemp(it) })
            }

            override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
                if (continuation.isActive) continuation.resume(null)
            }
        }
        picker.delegate = delegate
        host.presentViewController(picker, animated = true, completion = null)
    }

    private fun copyToTemp(url: NSURL): String? {
        val accessed = url.startAccessingSecurityScopedResource()
        return try {
            val destination = "${NSTemporaryDirectory()}import-${platform.Foundation.NSUUID().UUIDString}.zip"
            NSFileManager.defaultManager.removeItemAtPath(destination, error = null)
            val sourcePath = url.path ?: return null
            if (NSFileManager.defaultManager.copyItemAtPath(sourcePath, toPath = destination, error = null)) destination else null
        } finally {
            if (accessed) url.stopAccessingSecurityScopedResource()
        }
    }
}
