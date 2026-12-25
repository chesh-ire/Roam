package com.example.roam.platform.permissions

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * Roam uses the system Photo Picker and the camera hand-off, neither of which needs a runtime
 * permission, so [Permission.MediaLibrary] is always granted. [Permission.Camera] is reported from
 * the manifest grant state for callers that want it.
 */
internal class AndroidPermissionController(private val context: Context) : PermissionController {
    override suspend fun status(permission: Permission): PermissionStatus = when (permission) {
        Permission.MediaLibrary -> PermissionStatus.Granted
        Permission.Camera -> if (
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        ) {
            PermissionStatus.Granted
        } else {
            PermissionStatus.NotDetermined
        }
    }

    // The flows that need these permissions request them through the system UI they launch.
    override suspend fun request(permission: Permission): PermissionStatus = status(permission)

    override fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
