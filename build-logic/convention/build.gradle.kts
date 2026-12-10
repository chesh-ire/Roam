plugins {
    `kotlin-dsl`
}

group = "com.example.roam.buildlogic"

// Plugins are compileOnly: the root build puts them on the classpath via
// `apply false` declarations, so convention plugins apply them by id.
dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
    compileOnly(libs.kotlin.composeCompilerGradlePlugin)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = libs.plugins.roam.kmp.library.get().pluginId
            implementationClass = "com.example.roam.buildlogic.KmpLibraryConventionPlugin"
        }
        register("kmpCompose") {
            id = libs.plugins.roam.kmp.compose.get().pluginId
            implementationClass = "com.example.roam.buildlogic.KmpComposeConventionPlugin"
        }
        register("feature") {
            id = libs.plugins.roam.feature.get().pluginId
            implementationClass = "com.example.roam.buildlogic.FeatureConventionPlugin"
        }
    }
}
