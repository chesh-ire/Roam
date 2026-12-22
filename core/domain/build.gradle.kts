plugins {
    alias(libs.plugins.roam.kmp.library)
    alias(libs.plugins.kotlin.serialization)
}

// Pure Kotlin: no Compose, SQLDelight, Android or platform modules allowed here.
kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            implementation(libs.kotlinx.serialization.json) // rich-text content format
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
