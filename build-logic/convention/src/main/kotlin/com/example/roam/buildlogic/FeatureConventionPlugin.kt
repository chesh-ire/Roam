package com.example.roam.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Feature module: Compose UI, presentation-layer libraries, and the core modules
 * every feature is allowed to see (domain, design system, navigation).
 * Features never depend on data, database or other features.
 * Each feature exposes a Koin module that declares its ViewModels.
 */
class FeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(KmpComposeConventionPlugin::class.java)

        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.commonMain.dependencies {
                implementation(project(":core:domain"))
                implementation(project(":core:designsystem"))
                implementation(project(":core:navigation"))
                implementation(libs.library("jetbrains-lifecycle-viewmodel-compose"))
                implementation(libs.library("jetbrains-lifecycle-runtime-compose"))
                implementation(libs.library("koin-core"))
                implementation(libs.library("koin-compose-viewmodel"))
            }
        }
    }
}
