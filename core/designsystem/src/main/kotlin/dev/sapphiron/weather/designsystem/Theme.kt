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
        primary = Color(0xFF1267D6),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD7E8FF),
        onPrimaryContainer = Color(0xFF002B5C),
        secondary = Color(0xFF006A6A),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFF9CF0EE),
        onSecondaryContainer = Color(0xFF002020),
        tertiary = Color(0xFF8C4A00),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFDCC2),
        onTertiaryContainer = Color(0xFF2E1500),
        background = Color(0xFFF5F8FD),
        onBackground = Color(0xFF111C2A),
        surface = Color(0xFFF5F8FD),
        onSurface = Color(0xFF111C2A),
        surfaceVariant = Color(0xFFDDE7F3),
        onSurfaceVariant = Color(0xFF45556A),
        outline = Color(0xFF7C8DA3),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
    )

private val DarkColors =
    darkColorScheme(
        primary = Color(0xFFA8C7FF),
        onPrimary = Color(0xFF00325F),
        primaryContainer = Color(0xFF0C4A86),
        onPrimaryContainer = Color(0xFFD7E8FF),
        secondary = Color(0xFF7AD9D6),
        onSecondary = Color(0xFF003737),
        secondaryContainer = Color(0xFF004F4F),
        onSecondaryContainer = Color(0xFF9CF0EE),
        tertiary = Color(0xFFFFB86B),
        onTertiary = Color(0xFF4B2600),
        tertiaryContainer = Color(0xFF6A3900),
        onTertiaryContainer = Color(0xFFFFDCC2),
        background = Color(0xFF0B121B),
        onBackground = Color(0xFFE3EDF9),
        surface = Color(0xFF0B121B),
        onSurface = Color(0xFFE3EDF9),
        surfaceVariant = Color(0xFF273445),
        onSurfaceVariant = Color(0xFFB8C6D9),
        outline = Color(0xFF8696AA),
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
