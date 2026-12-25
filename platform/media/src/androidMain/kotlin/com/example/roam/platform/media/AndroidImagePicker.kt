package com.example.roam.platform.media

import android.content.Context
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia

/**
 * The system Photo Picker. It needs no storage permission and returns short-lived `content://`
 * URIs, so callers must copy the bytes into app storage promptly.
 */
internal class AndroidImagePicker(private val context: Context) : ImagePicker {
    override suspend fun pickImages(maxItems: Int): List<PickedImage> {
        val activity = MediaHost.activity ?: throw NoActivityException()
        val request = PickVisualMediaRequest(PickVisualMedia.ImageOnly)
        val uris = if (maxItems <= 1) {
            listOfNotNull(activity.awaitResult(registryKey("pick"), PickVisualMedia(), request))
        } else {
            activity.awaitResult(registryKey("pickMany"), PickMultipleVisualMedia(maxItems), request)
        }
        return uris.map { uri ->
            val mimeType = context.contentResolver.getType(uri)
            PickedImage(uri.toString(), mimeType, imageExtensionFor(mimeType))
        }
    }
}

