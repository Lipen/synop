import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    `kotlin-dsl`
}

group = "dev.sapphiron.weather.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
    compileOnly(libs.ksp.gradlePlugin)
    compileOnly(libs.hilt.gradlePlugin)
    compileOnly(libs.spotless.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("weatherAndroidApplication") {
            id = "weather.android.application"
            implementationClass = "dev.sapphiron.weather.buildlogic.WeatherAndroidApplicationPlugin"
        }
        register("weatherAndroidLibrary") {
            id = "weather.android.library"
            implementationClass = "dev.sapphiron.weather.buildlogic.WeatherAndroidLibraryPlugin"
        }
        register("weatherKotlinJvm") {
            id = "weather.kotlin.jvm"
            implementationClass = "dev.sapphiron.weather.buildlogic.WeatherKotlinJvmPlugin"
        }
    }
}
