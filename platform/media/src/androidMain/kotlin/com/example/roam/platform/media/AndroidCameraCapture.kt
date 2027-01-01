package com.example.roam.platform.media

import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Captures a photo through the system camera app with [TakePicture]. The app declares no camera
 * permission, so the OS does not require one for this hand-off. The photo is written to a private
 * cache file exposed to the camera through a [FileProvider]; the caller copies it into app storage.
 */
internal class AndroidCameraCapture(private val context: Context) : CameraCapture {
    override val isAvailable: Boolean
        get() = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)

    override suspend fun capturePhoto(): PickedImage? {
        if (!isAvailable) return null

        val file = withContext(Dispatchers.IO) {
            val directory = File(context.cacheDir, "camera").apply { mkdirs() }
            directory.listFiles()?.forEach { it.delete() } // earlier captures were copied or abandoned
            File.createTempFile("capture", ".jpg", directory)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return try {
            if (awaitResult(registryKey("capture"), TakePicture(), uri)) {
                PickedImage(file.absolutePath, "image/jpeg", "jpg")
            } else {
                file.delete()
                null
            }
        } catch (e: Exception) {
            file.delete()
            throw e // reported to the user, unlike a cancelled capture
        }
    }
}
