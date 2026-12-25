package com.example.roam.platform.permissions

/** The desktop reads local files directly; nothing needs granting. */
internal class DesktopPermissionController : PermissionController {
    override suspend fun status(permission: Permission) = PermissionStatus.Granted
    override suspend fun request(permission: Permission) = PermissionStatus.Granted
    override fun openAppSettings() = Unit
}
