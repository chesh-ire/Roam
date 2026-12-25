package com.example.roam.platform.media

/** Desktop has no reliable built-in camera path, so capture is unavailable here. */
internal class DesktopCameraCapture : CameraCapture {
    override val isAvailable: Boolean = false
    override suspend fun capturePhoto(): PickedImage? = null
}
