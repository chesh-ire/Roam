plugins {
    alias(libs.plugins.roam.feature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":platform:filesystem"))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
