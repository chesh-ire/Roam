plugins {
    alias(libs.plugins.roam.kmp.library)
    alias(libs.plugins.kotlin.serialization)
}

// Route definitions only: no Compose, navigation library or feature dependencies.
kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.serialization.core)
        }
    }
}
