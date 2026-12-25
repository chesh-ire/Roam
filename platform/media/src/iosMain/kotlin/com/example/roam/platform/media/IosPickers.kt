package com.example.roam.platform.media

import kotlin.coroutines.resume
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSItemProvider
import platform.Foundation.NSURL
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerImageURL
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.darwin.NSObject

private fun topViewController(): UIViewController? {
    var controller = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (controller?.presentedViewController != null) controller = controller.presentedViewController
    return controller
}

/** Presents a [PHPickerViewController] for multiple images. */
internal class IosImagePicker : ImagePicker {
    override suspend fun pickImages(maxItems: Int): List<PickedImage> =
        suspendCancellableCoroutine { continuation ->
            val host = topViewController()
            if (host == null) {
                continuation.resume(emptyList())
                return@suspendCancellableCoroutine
            }
            val configuration = PHPickerConfiguration().apply {
                selectionLimit = maxItems.toLong()
                setFilter(PHPickerFilter.imagesFilter())
            }
            val picker = PHPickerViewController(configuration)
            val delegate = object : NSObject(), PHPickerViewControllerDelegateProtocol {
                override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
                    picker.dismissViewControllerAnimated(true, completion = null)
                    @Suppress("UNCHECKED_CAST")
                    val results = didFinishPicking as List<PHPickerResult>
                    loadImages(results) { images ->
                        if (continuation.isActive) continuation.resume(images)
                    }
                }
            }
            picker.delegate = delegate
            host.presentViewController(picker, animated = true, completion = null)
        }

    @OptIn(ExperimentalForeignApi::class)
    private fun loadImages(results: List<PHPickerResult>, onDone: (List<PickedImage>) -> Unit) {
        if (results.isEmpty()) {
            onDone(emptyList())
            return
        }
        val images = mutableListOf<PickedImage>()
        var remaining = results.size
        results.forEach { result ->
            val provider: NSItemProvider = result.itemProvider
            provider.loadFileRepresentationForTypeIdentifier("public.image") { url: NSURL?, _ ->
                url?.path?.let { images.add(PickedImage(it, "image/jpeg", "jpg")) }
                remaining -= 1
                if (remaining == 0) onDone(images.toList())
            }
        }
    }
}

/** Presents the camera through [UIImagePickerController]. */
internal class IosCameraCapture : CameraCapture {
    override val isAvailable: Boolean
        get() = UIImagePickerController.isSourceTypeAvailable(
            UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera,
        )

    override suspend fun capturePhoto(): PickedImage? = suspendCancellableCoroutine { continuation ->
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
                picker.dismissViewControllerAnimated(true, completion = null)
                val url = didFinishPickingMediaWithInfo[UIImagePickerControllerImageURL] as? NSURL
                if (continuation.isActive) continuation.resume(url?.path?.let { PickedImage(it, "image/jpeg", "jpg") })
            }

            override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
                picker.dismissViewControllerAnimated(true, completion = null)
                if (continuation.isActive) continuation.resume(null)
            }
        }
        picker.delegate = delegate
        host.presentViewController(picker, animated = true, completion = null)
    }
}
