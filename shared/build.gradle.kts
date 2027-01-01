import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    alias(libs.plugins.roam.kmp.compose)
}

// Composition root: the only module that sees every feature, data and platform module.
kotlin {
    targets.withType<KotlinNativeTarget>().configureEach {
        binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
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
            implementation(project(":platform:permissions"))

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

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi)
            packageName = "Roam"
            packageVersion = "1.0.0"
            // From :shared:suggestRuntimeModules. The bundled runtime has only what is listed, and
            // without java.sql the packaged app cannot open its database.
            modules("java.instrument", "java.prefs", "java.sql", "jdk.unsupported")
        }
    }
}
