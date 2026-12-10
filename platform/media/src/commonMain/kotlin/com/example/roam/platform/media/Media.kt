package com.example.roam.platform.media

enum class MediaType { Photo, Video }

/**
 * Media returned by the platform picker or camera.
 * [uri] is a platform URI (content://, file://, or a PHAsset local identifier);
 * copy it into app storage with `FileStorage` before persisting a reference.
 */
data class PickedMedia(
    val uri: String,
    val type: MediaType,
    val mimeType: String?,
)

/** Selects existing media from the device library. Returns an empty list if the user cancels. */
interface MediaPicker {
    suspend fun pick(types: Set<MediaType>, maxItems: Int = 1): List<PickedMedia>
}

/** Captures new media with the device camera. Returns null if the user cancels. */
interface CameraCapture {
    val isAvailable: Boolean
    suspend fun capture(type: MediaType): PickedMedia?
}
