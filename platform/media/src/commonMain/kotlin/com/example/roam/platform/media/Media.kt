package com.example.roam.platform.media

/**
 * An image chosen from the library or captured by the camera.
 *
 * @property uri a platform URI (content://, file://, a path or a PHAsset identifier). It may be
 * temporary, so copy it into app storage promptly.
 * @property mimeType the source MIME type if known, e.g. "image/jpeg".
 * @property fileExtension a lowercase extension to store the copy under, e.g. "jpg".
 */
data class PickedImage(
    val uri: String,
    val mimeType: String?,
    val fileExtension: String,
)

/** Selects existing images from the device library. Returns an empty list if the user cancels. */
interface ImagePicker {
    /** @param maxItems upper bound on the selection; implementations may select fewer. */
    suspend fun pickImages(maxItems: Int = 10): List<PickedImage>
}

/** Captures a new photograph with the device camera. Returns null if unavailable or cancelled. */
interface CameraCapture {
    val isAvailable: Boolean
    suspend fun capturePhoto(): PickedImage?
}
