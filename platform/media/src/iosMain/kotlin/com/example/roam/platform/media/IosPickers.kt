package com.example.roam.platform.media

import kotlin.coroutines.resume
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.Foundation.NSFileManager
import platform.Foundation.NSItemProvider
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.writeToFile
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

private fun topViewController(): UIViewController? {
    var controller = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (controller?.presentedViewController != null) controller = controller.presentedViewController
    return controller
}

/** Where picked images wait to be copied into app storage. Emptied before each use. */
private fun temporaryPath(extension: String): String =
    "${NSTemporaryDirectory()}$TEMPORARY_PREFIX${NSUUID().UUIDString}.$extension"

@OptIn(ExperimentalForeignApi::class)
private fun clearTemporaryImages() {
    val files = NSFileManager.defaultManager
    files.contentsOfDirectoryAtPath(NSTemporaryDirectory(), error = null).orEmpty()
        .filterIsInstance<String>()
        .filter { it.startsWith(TEMPORARY_PREFIX) }
        .forEach { files.removeItemAtPath("${NSTemporaryDirectory()}$it", error = null) }
}

private const val TEMPORARY_PREFIX = "roam-picked-"
private const val JPEG_QUALITY = 0.9

/** Presents a [PHPickerViewController] for multiple images. */
internal class IosImagePicker : ImagePicker {
    private var activeDelegate: NSObject? = null // the picker itself only holds it weakly

    override suspend fun pickImages(maxItems: Int): List<PickedImage> =
        suspendCancellableCoroutine { continuation ->
            val host = topViewController()
            if (host == null) {
                continuation.resume(emptyList())
                return@suspendCancellableCoroutine
            }
            clearTemporaryImages()
            val configuration = PHPickerConfiguration().apply {
                selectionLimit = maxItems.toLong()
                setFilter(PHPickerFilter.imagesFilter())
            }
            val picker = PHPickerViewController(configuration)
            val delegate = object : NSObject(), PHPickerViewControllerDelegateProtocol {
                override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
                    activeDelegate = null
                    picker.dismissViewControllerAnimated(true, completion = null)
                    @Suppress("UNCHECKED_CAST")
                    val results = didFinishPicking as List<PHPickerResult>
                    loadImages(results) { images ->
                        if (continuation.isActive) continuation.resume(images)
                    }
                }
            }
            activeDelegate = delegate
            picker.delegate = delegate
            host.presentViewController(picker, animated = true, completion = null)
        }

    @OptIn(ExperimentalForeignApi::class)
    private fun loadImages(results: List<PHPickerResult>, onDone: (List<PickedImage>) -> Unit) {
        if (results.isEmpty()) {
            onDone(emptyList())
            return
        }
        val images = arrayOfNulls<PickedImage>(results.size) // in the order they were chosen
        var remaining = results.size
        results.forEachIndexed { index, result ->
            val provider: NSItemProvider = result.itemProvider
            provider.loadFileRepresentationForTypeIdentifier("public.image") { url: NSURL?, _ ->
                // The file is deleted as soon as this handler returns, so copy it here. Handlers run
                // on any thread, so the results are gathered on the main one.
                val image = url?.path?.let(::copyToTemporary)
                dispatch_async(dispatch_get_main_queue()) {
                    images[index] = image
                    remaining -= 1
                    if (remaining == 0) onDone(images.filterNotNull())
                }
            }
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun copyToTemporary(path: String): PickedImage? {
        val extension = path.substringAfterLast('/').substringAfterLast('.', "jpg").lowercase()
        val destination = temporaryPath(extension)
        val isCopied = NSFileManager.defaultManager.copyItemAtPath(path, toPath = destination, error = null)
        return if (isCopied) PickedImage(destination, imageMimeTypeFor(extension), extension) else null
    }
}

/** Presents the camera through [UIImagePickerController]. */
internal class IosCameraCapture : CameraCapture {
    private var activeDelegate: NSObject? = null // the picker itself only holds it weakly

    override val isAvailable: Boolean
        get() = UIImagePickerController.isSourceTypeAvailable(
            UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera,
        )

    override suspend fun capturePhoto(): PickedImage? {
        clearTemporaryImages()
        val photo = takePhoto() ?: return null
        return withContext(Dispatchers.Default) {
            // A new photo exists only in memory: unlike one from the library, it has no file yet.
            val path = temporaryPath("jpg")
            val isWritten = UIImageJPEGRepresentation(photo, JPEG_QUALITY)?.writeToFile(path, atomically = true) == true
            if (!isWritten) throw IllegalStateException("The photo could not be stored")
            PickedImage(path, "image/jpeg", "jpg")
        }
    }

    private suspend fun takePhoto(): UIImage? = suspendCancellableCoroutine { continuation ->
        val host = topViewController()
        if (host == null || !isAvailable) {
            continuation.resume(null)
            return@suspendCancellableCoroutine
        }
        val picker = UIImagePickerController().apply {
            sourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
        }
        val delegate = object : NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {
            override fun imagePickerController(
                picker: UIImagePickerController,
                didFinishPickingMediaWithInfo: Map<Any?, *>,
            ) {
                activeDelegate = null
                picker.dismissViewControllerAnimated(true, completion = null)
                val photo = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
                if (continuation.isActive) continuation.resume(photo)
            }

            override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
                activeDelegate = null
                picker.dismissViewControllerAnimated(true, completion = null)
                if (continuation.isActive) continuation.resume(null)
            }
        }
        activeDelegate = delegate
        picker.delegate = delegate
        host.presentViewController(picker, animated = true, completion = null)
    }
}
