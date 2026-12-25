package com.example.roam.platform.filesystem

import kotlin.uuid.Uuid

/** A unique relative path under [directory], e.g. "media/5f3c….jpg". Globally unique, so no collisions. */
internal fun uniqueRelativePath(directory: String, extension: String): String {
    val name = Uuid.random().toString() + "." + extension.trimStart('.')
    return if (directory.isEmpty()) name else "${directory.trimEnd('/')}/$name"
}
