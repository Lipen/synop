package dev.sapphiron.weather.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors =
    lightColorScheme(
        primary = Color(0xFF1F5F5B),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFC7EAE4),
        onPrimaryContainer = Color(0xFF063733),
        secondary = Color(0xFF3D6F6A),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFBFE6E0),
        onSecondaryContainer = Color(0xFF0D3532),
        tertiary = Color(0xFF9A5B2E),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFDCC2),
        onTertiaryContainer = Color(0xFF341A00),
        background = Color(0xFFF6F4EF),
        onBackground = Color(0xFF17201F),
        surface = Color(0xFFF6F4EF),
        onSurface = Color(0xFF17201F),
        surfaceVariant = Color(0xFFE4E7E1),
        onSurfaceVariant = Color(0xFF44524F),
        outline = Color(0xFF74817E),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
    )

private val DarkColors =
    darkColorScheme(
        primary = Color(0xFF8BD5CE),
        onPrimary = Color(0xFF003735),
        primaryContainer = Color(0xFF0D4B47),
        onPrimaryContainer = Color(0xFFB8F1EA),
        secondary = Color(0xFF9CCFC8),
        onSecondary = Color(0xFF123F3B),
        secondaryContainer = Color(0xFF234F4B),
        onSecondaryContainer = Color(0xFFB8ECE5),
        tertiary = Color(0xFFE6B58A),
        onTertiary = Color(0xFF4A2800),
        tertiaryContainer = Color(0xFF5F3B16),
        onTertiaryContainer = Color(0xFFFFDCC2),
        background = Color(0xFF0D1312),
        onBackground = Color(0xFFDDE8E4),
        surface = Color(0xFF0D1312),
        onSurface = Color(0xFFDDE8E4),
        surfaceVariant = Color(0xFF1F2A28),
        onSurfaceVariant = Color(0xFFAEC0BA),
        outline = Color(0xFF7D908B),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
    )

private val WeatherShapes =
    Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(30.dp),
    )

@Composable
fun WeatherTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        shapes = WeatherShapes,
        content = content,
    )
}
