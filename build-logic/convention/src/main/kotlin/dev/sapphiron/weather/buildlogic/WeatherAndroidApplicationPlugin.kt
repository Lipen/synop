package dev.sapphiron.weather.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

private const val RELEASE_VERSION_CODE_OFFSET = 50
private const val DEV_VERSION_CODE_OFFSET = 60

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
                    val projectVersion =
                        providers
                            .fileContents(rootProject.layout.projectDirectory.file("VERSION"))
                            .asText
                            .orNull
                            ?.trim()
                            ?.takeIf { it.isNotEmpty() }
                            ?: "0.0.0"
                    val parts = projectVersion.split(".")
                    val baseVersionCode =
                        (parts.getOrNull(0)?.toIntOrNull() ?: 0) * 1_000_000 +
                            (parts.getOrNull(1)?.toIntOrNull() ?: 0) * 10_000 +
                            (parts.getOrNull(2)?.toIntOrNull() ?: 0) * 100
                    val releaseName = providers.environmentVariable("VERSION_NAME").orNull?.takeIf { it.isNotBlank() }
                    versionCode = baseVersionCode + if (releaseName != null) RELEASE_VERSION_CODE_OFFSET else DEV_VERSION_CODE_OFFSET
                    versionName = releaseName ?: "$projectVersion-dev"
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
                    debug {
                        applicationIdSuffix = ".debug"
                        signingConfig =
                            signingConfigs.findByName("release")
                                ?: signingConfigs.getByName("debug")
                    }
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
