package dev.sapphiron.weather.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors =
    lightColorScheme(
        primary = Color(0xFF3A4E8C),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFDCE3F8),
        onPrimaryContainer = Color(0xFF12204A),
        secondary = Color(0xFF5A6480),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDEE3F0),
        onSecondaryContainer = Color(0xFF1A2238),
        tertiary = Color(0xFFA05E16),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFE0BE),
        onTertiaryContainer = Color(0xFF321A00),
        background = Color(0xFFF7F6F2),
        onBackground = Color(0xFF1A1C22),
        surface = Color(0xFFF7F6F2),
        onSurface = Color(0xFF1A1C22),
        surfaceVariant = Color(0xFFE4E6EE),
        onSurfaceVariant = Color(0xFF454B5C),
        outline = Color(0xFF757B8D),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
    )

private val DarkColors =
    darkColorScheme(
        primary = Color(0xFFB0C2F5),
        onPrimary = Color(0xFF152452),
        primaryContainer = Color(0xFF2A3C70),
        onPrimaryContainer = Color(0xFFDCE3FF),
        secondary = Color(0xFFBCC5E0),
        onSecondary = Color(0xFF25304A),
        secondaryContainer = Color(0xFF3A4560),
        onSecondaryContainer = Color(0xFFD9E1F9),
        tertiary = Color(0xFFF0B87A),
        onTertiary = Color(0xFF4A2800),
        tertiaryContainer = Color(0xFF6A4213),
        onTertiaryContainer = Color(0xFFFFDCBB),
        background = Color(0xFF0E1016),
        onBackground = Color(0xFFE2E4EC),
        surface = Color(0xFF0E1016),
        onSurface = Color(0xFFE2E4EC),
        surfaceVariant = Color(0xFF1D2028),
        onSurfaceVariant = Color(0xFFB4B9C8),
        outline = Color(0xFF858B9C),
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

@Immutable
data class SynopChartColors(
    val precipitation: Color,
)

private val LightChartColors = SynopChartColors(precipitation = Color(0xFF2E7FB8))
private val DarkChartColors = SynopChartColors(precipitation = Color(0xFF7CC4F2))

val LocalSynopChartColors = staticCompositionLocalOf { LightChartColors }

@Composable
fun WeatherTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalSynopChartColors provides if (darkTheme) DarkChartColors else LightChartColors,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            shapes = WeatherShapes,
            content = content,
        )
    }
}
