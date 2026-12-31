package dev.sapphiron.weather.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors =
    lightColorScheme(
        primary = Color(0xFF2E6FAD),
        onPrimary = Color(0xFFFFFFFF),
        background = Color(0xFFF7FAFD),
        surface = Color(0xFFF7FAFD),
    )

private val DarkColors =
    darkColorScheme(
        primary = Color(0xFF8FC2F5),
        onPrimary = Color(0xFF00325A),
        background = Color(0xFF0E141A),
        surface = Color(0xFF0E141A),
    )

@Composable
fun WeatherTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
