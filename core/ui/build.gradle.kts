plugins {
    id("weather.android.library")
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "dev.sapphiron.weather.core.ui"

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":core:domain"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
}
