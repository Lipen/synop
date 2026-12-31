package dev.sapphiron.weather.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class WeatherAndroidApplicationPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
            pluginManager.apply("com.diffplug.spotless")

            extensions.configure<ApplicationExtension> {
                namespace = "dev.sapphiron.weather"
                compileSdk {
                    version = release(37) {
                        minorApiLevel = 2
                    }
                }
                defaultConfig {
                    applicationId = "dev.sapphiron.weather"
                    minSdk = 29
                    targetSdk = 37
                    versionCode = 1
                    versionName = "0.1.0"
                }
                buildFeatures { compose = true }
                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_17
                    targetCompatibility = JavaVersion.VERSION_17
                }
                lint {
                    warningsAsErrors = true
                    abortOnError = true
                    checkTestSources = false
                    disable += setOf("GradleDependency", "NewerVersionAvailable")
                }
                buildTypes {
                    release {
                        isMinifyEnabled = true
                        isShrinkResources = true
                        proguardFiles(
                            getDefaultProguardFile("proguard-android-optimize.txt"),
                            "proguard-rules.pro",
                        )
                    }
                }
            }
            configureSpotless()
        }
    }
}
