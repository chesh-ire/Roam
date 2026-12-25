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
