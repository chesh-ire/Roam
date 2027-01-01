package com.example.roam.platform.media

/** A file extension for a known image [mimeType], defaulting to "jpg". */
fun imageExtensionFor(mimeType: String?): String = when (mimeType?.lowercase()) {
    "image/png" -> "png"
    "image/gif" -> "gif"
    "image/webp" -> "webp"
    "image/heic", "image/heif" -> "heic"
    "image/bmp" -> "bmp"
    "image/tiff" -> "tiff"
    else -> "jpg"
}

/** The MIME type of a known image [extension], or null. */
fun imageMimeTypeFor(extension: String): String? = when (extension.lowercase()) {
    "jpg", "jpeg" -> "image/jpeg"
    "png" -> "image/png"
    "gif" -> "image/gif"
    "webp" -> "image/webp"
    "heic", "heif" -> "image/heic"
    "bmp" -> "image/bmp"
    "tif", "tiff" -> "image/tiff"
    else -> null
}
