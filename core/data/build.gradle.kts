plugins {
    alias(libs.plugins.roam.kmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:domain"))
            implementation(project(":core:common"))
            implementation(project(":core:database"))
        }
    }
}
