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
                    versionCode = providers.environmentVariable("VERSION_CODE").orNull?.toIntOrNull() ?: 5
                    versionName = providers.environmentVariable("VERSION_NAME").orNull?.takeIf { it.isNotBlank() } ?: "0.5.0-dev"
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
                val releaseKeystorePath = System.getenv("RELEASE_KEYSTORE_PATH")
                val releaseStorePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                val releaseKeyAlias = System.getenv("RELEASE_KEY_ALIAS")
                val releaseKeyPassword = System.getenv("RELEASE_KEY_PASSWORD")
                val hasReleaseSigning =
                    !releaseKeystorePath.isNullOrBlank() &&
                        !releaseStorePassword.isNullOrBlank() &&
                        !releaseKeyAlias.isNullOrBlank() &&
                        !releaseKeyPassword.isNullOrBlank() &&
                        file(releaseKeystorePath).exists()
                signingConfigs {
                    if (hasReleaseSigning) {
                        create("release") {
                            storeFile = file(releaseKeystorePath!!)
                            storePassword = releaseStorePassword
                            keyAlias = releaseKeyAlias
                            keyPassword = releaseKeyPassword
                        }
                    }
                }
                buildTypes {
                    release {
                        isMinifyEnabled = true
                        isShrinkResources = true
                        proguardFiles(
                            getDefaultProguardFile("proguard-android-optimize.txt"),
                            "proguard-rules.pro",
                        )
                        signingConfig =
                            signingConfigs.findByName("release")
                                ?: signingConfigs.getByName("debug")
                    }
                }
            }
            configureSpotless()
        }
    }
}
