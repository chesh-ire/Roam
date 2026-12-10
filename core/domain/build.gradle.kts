plugins {
    alias(libs.plugins.roam.kmp.library)
}

// Pure Kotlin: no Compose, SQLDelight, Android or platform modules allowed here.
kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
        }
    }
}
