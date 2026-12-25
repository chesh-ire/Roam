package com.example.roam.platform.permissions

import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusDenied
import platform.AVFoundation.AVAuthorizationStatusNotDetermined
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.requestAccessForMediaType
import platform.Foundation.NSURL
import platform.Photos.PHAuthorizationStatusAuthorized
import platform.Photos.PHAuthorizationStatusDenied
import platform.Photos.PHAuthorizationStatusLimited
import platform.Photos.PHAuthorizationStatusNotDetermined
import platform.Photos.PHPhotoLibrary
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString

internal class IosPermissionController : PermissionController {
    override suspend fun status(permission: Permission): PermissionStatus = when (permission) {
        Permission.Camera -> when (AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)) {
            AVAuthorizationStatusAuthorized -> PermissionStatus.Granted
            AVAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
            AVAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
            else -> PermissionStatus.Denied
        }
        Permission.MediaLibrary -> when (PHPhotoLibrary.authorizationStatus()) {
            PHAuthorizationStatusAuthorized, PHAuthorizationStatusLimited -> PermissionStatus.Granted
            PHAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
            PHAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
            else -> PermissionStatus.Denied
        }
    }

    override suspend fun request(permission: Permission): PermissionStatus = when (permission) {
        Permission.Camera -> suspendCancellableCoroutine { continuation ->
            AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { granted ->
                continuation.resume(if (granted) PermissionStatus.Granted else PermissionStatus.PermanentlyDenied)
            }
        }
        Permission.MediaLibrary -> status(permission)
    }

    override fun openAppSettings() {
        val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return
        UIApplication.sharedApplication.openURL(url)
    }
}
