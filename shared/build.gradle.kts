import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    alias(libs.plugins.roam.kmp.compose)
}

val roamId = providers.gradleProperty("roam.applicationId")
val roamVersion = providers.gradleProperty("roam.version")
val roamBuildNumber = providers.gradleProperty("roam.buildNumber")

abstract class GenerateVersion : DefaultTask() {
    @get:Input abstract val version: Property<String>
    @get:OutputDirectory abstract val directory: DirectoryProperty

    @TaskAction
    fun generate() = directory.file("RoamVersion.kt").get().asFile.writeText(
        "package com.example.roam\n\ninternal const val ROAM_VERSION = \"${version.get()}\"\n",
    )
}

/** Xcode cannot read gradle.properties, so this catches the two drifting apart. */
abstract class CheckIosIdentity : DefaultTask() {
    @get:Input abstract val expected: MapProperty<String, String>
    @get:InputFile abstract val config: RegularFileProperty

    @TaskAction
    fun check() {
        val lines = config.get().asFile.readLines()
        expected.get().forEach { (key, value) ->
            if ("$key = $value" !in lines) throw GradleException("iosApp/Config.xcconfig should contain: $key = $value")
        }
    }
}

val generateVersion = tasks.register<GenerateVersion>("generateVersion") {
    version = roamVersion
    directory = layout.buildDirectory.dir("generated/version")
}
val checkIosIdentity = tasks.register<CheckIosIdentity>("checkIosIdentity") {
    expected.put("PRODUCT_BUNDLE_IDENTIFIER", roamId)
    expected.put("MARKETING_VERSION", roamVersion)
    expected.put("CURRENT_PROJECT_VERSION", roamBuildNumber)
    config = rootProject.layout.projectDirectory.file("iosApp/Config.xcconfig")
}
tasks.named("check") { dependsOn(checkIosIdentity) }

// Composition root: the only module that sees every feature, data and platform module.
kotlin {
    targets.withType<KotlinNativeTarget>().configureEach {
        binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain { kotlin.srcDir(generateVersion) }
        commonMain.dependencies {
            implementation(project(":core:common"))
            implementation(project(":core:domain"))
            implementation(project(":core:data"))
            implementation(project(":core:database"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:navigation"))

            implementation(project(":feature:home"))
            implementation(project(":feature:journal"))
            implementation(project(":feature:capture"))
            implementation(project(":feature:collections"))
            implementation(project(":feature:search"))
            implementation(project(":feature:settings"))

            implementation(project(":platform:media"))
            implementation(project(":platform:filesystem"))

            implementation(libs.koin.core)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.jetbrains.navigation.compose)
            implementation(libs.jetbrains.lifecycle.runtime.compose)
        }
        getByName("desktopTest").dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.koin.test)
            implementation(libs.compose.ui.test)
        }
        getByName("desktopMain").dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.swing) // Dispatchers.Main on desktop
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.example.roam.MainKt"
        // Packaging needs a JDK with jpackage, which Android Studio's does not have.
        providers.gradleProperty("roam.packagingJdk").orNull?.let { javaHome = it }

        // Shrinking saves little beside the bundled runtime, and would need rules for every library
        // that uses reflection.
        buildTypes.release.proguard { isEnabled = false }

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi)
            packageName = "Roam"
            packageVersion = roamVersion.get()
            description = "A field journal for the curious."
            vendor = "Roam"
            // From :shared:suggestRuntimeModules. The bundled runtime has only what is listed, and
            // without java.sql the packaged app cannot open its database.
            modules("java.instrument", "java.prefs", "java.sql", "jdk.unsupported")

            macOS {
                bundleID = roamId.get()
                packageBuildVersion = roamBuildNumber.get()
                appCategory = "public.app-category.lifestyle"
                iconFile = project.file("icons/roam.icns")
            }
            windows {
                iconFile = project.file("icons/roam.ico")
                menuGroup = "Roam"
                shortcut = true
                perUserInstall = true
                // Identifies Roam to the installer, so that a new version replaces the old. Never change it.
                upgradeUuid = "ec002862-248e-4e17-bef2-306d5dc15338"
            }
        }
    }
}
