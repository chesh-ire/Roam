pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Roam"

// Application
include(":app")    // Android application shell
include(":shared") // Compose Multiplatform app: composition root for Android, iOS and desktop

// Core
include(":core:common")
include(":core:domain")
include(":core:data")
include(":core:database")
include(":core:designsystem")
include(":core:navigation")

// Features
include(":feature:home")
include(":feature:journal")
include(":feature:capture")
include(":feature:collections")
include(":feature:search")
include(":feature:settings")

// Platform capabilities
include(":platform:media")
include(":platform:filesystem")
include(":platform:permissions")
