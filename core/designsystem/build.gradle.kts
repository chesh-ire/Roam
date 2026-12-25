plugins {
    alias(libs.plugins.roam.kmp.compose)
}

kotlin {
    android {
        // Packages composeResources (the bundled fonts) into the Android artifact.
        androidResources.enable = true
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.components.resources)
            implementation(libs.coil.compose)
        }
        getByName("desktopTest").dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.compose.ui.test)
            implementation(compose.desktop.currentOs)
        }
    }
}

compose.resources {
    packageOfResClass = "com.example.roam.core.designsystem.resources"
}
