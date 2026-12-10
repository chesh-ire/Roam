package com.example.roam.buildlogic

import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.library(alias: String) = findLibrary(alias).get()

internal fun VersionCatalog.version(alias: String): String = findVersion(alias).get().requiredVersion

/**
 * Android namespace derived from the Gradle path, e.g. `:core:designsystem` ->
 * `com.example.roam.core.designsystem`.
 */
internal val Project.roamNamespace: String
    get() = "com.example.roam" + path.replace(':', '.').replace('-', '_')
