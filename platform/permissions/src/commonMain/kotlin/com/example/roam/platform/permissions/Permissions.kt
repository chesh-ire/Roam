package com.example.roam.platform.permissions

enum class Permission { Camera, MediaLibrary }

enum class PermissionStatus {
    /** Never requested; asking will show the system prompt. */
    NotDetermined,
    Granted,
    /** Denied, but asking again may still show the system prompt. */
    Denied,
    /** Denied with no further system prompt; only the system settings can grant it. */
    PermanentlyDenied,
}

interface PermissionController {
    suspend fun status(permission: Permission): PermissionStatus

    /** Shows the system prompt when possible and returns the resulting status. */
    suspend fun request(permission: Permission): PermissionStatus

    /** Opens the system settings page for this app. */
    fun openAppSettings()
}
