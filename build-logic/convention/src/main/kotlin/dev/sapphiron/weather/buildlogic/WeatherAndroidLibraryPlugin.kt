package dev.sapphiron.weather.buildlogic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class WeatherAndroidLibraryPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.library")
            pluginManager.apply("com.diffplug.spotless")

            extensions.configure<LibraryExtension> {
                compileSdk {
                    version = release(37) {
                        minorApiLevel = 2
                    }
                }
                defaultConfig {
                    minSdk = 29
                }
                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_17
                    targetCompatibility = JavaVersion.VERSION_17
                }
                lint {
                    warningsAsErrors = true
                    abortOnError = true
                    checkTestSources = false
                    disable += "AppBundleLocaleChanges"
                }
            }
            configureSpotless()
        }
    }
}
