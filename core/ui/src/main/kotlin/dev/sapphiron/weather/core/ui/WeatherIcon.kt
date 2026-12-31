package dev.sapphiron.weather.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import dev.sapphiron.weather.domain.model.WeatherCondition
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WeatherIcon(
    condition: WeatherCondition,
    isDay: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sunColor = if (isDay) Color(0xFFF6B93B) else Color(0xFFD7E3F4)
        val cloudColor = Color(0xFFD9E2EC)
        val darkCloud = Color(0xFFAEBCCB)
        val rainColor = Color(0xFF4A90E2)
        val snowColor = Color(0xFFF4F8FC)
        when (condition) {
            WeatherCondition.CLEAR -> {
                drawSun(Offset(w * 0.5f, h * 0.5f), w * 0.16f, sunColor)
            }

            WeatherCondition.MAINLY_CLEAR -> {
                drawSun(Offset(w * 0.42f, h * 0.42f), w * 0.12f, sunColor)
                drawCloud(Offset(w * 0.56f, h * 0.56f), w * 0.32f, cloudColor)
            }

            WeatherCondition.PARTLY_CLOUDY -> {
                drawSun(Offset(w * 0.38f, h * 0.36f), w * 0.11f, sunColor)
                drawCloud(Offset(w * 0.54f, h * 0.5f), w * 0.38f, cloudColor)
            }

            WeatherCondition.OVERCAST,
            WeatherCondition.UNKNOWN,
            -> {
                drawCloud(Offset(w * 0.5f, h * 0.46f), w * 0.42f, cloudColor)
            }

            WeatherCondition.FOG -> {
                drawCloud(Offset(w * 0.5f, h * 0.38f), w * 0.36f, darkCloud)
                drawFogLines(w, h)
            }

            WeatherCondition.DRIZZLE,
            WeatherCondition.FREEZING_DRIZZLE,
            WeatherCondition.RAIN,
            WeatherCondition.FREEZING_RAIN,
            WeatherCondition.RAIN_SHOWERS,
            -> {
                drawCloud(Offset(w * 0.5f, h * 0.38f), w * 0.4f, cloudColor)
                drawRain(w, h, rainColor, drops = if (condition == WeatherCondition.DRIZZLE) 3 else 5)
            }

            WeatherCondition.SNOW,
            WeatherCondition.SNOW_SHOWERS,
            -> {
                drawCloud(Offset(w * 0.5f, h * 0.38f), w * 0.4f, cloudColor)
                drawSnow(w, h, snowColor)
            }

            WeatherCondition.THUNDERSTORM -> {
                drawCloud(Offset(w * 0.5f, h * 0.36f), w * 0.4f, darkCloud)
                drawLightning(w, h)
            }
        }
    }
}

private fun DrawScope.drawSun(
    center: Offset,
    radius: Float,
    color: Color,
) {
    drawCircle(color = color, radius = radius, center = center)
    val rayStart = radius * 1.35f
    val rayEnd = radius * 1.85f
    for (i in 0 until 8) {
        val angle = Math.PI / 4 * i
        val dx = cos(angle).toFloat()
        val dy = sin(angle).toFloat()
        drawLine(
            color = color,
            start = Offset(center.x + dx * rayStart, center.y + dy * rayStart),
            end = Offset(center.x + dx * rayEnd, center.y + dy * rayEnd),
            strokeWidth = radius * 0.18f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawCloud(
    center: Offset,
    width: Float,
    color: Color,
) {
    val height = width * 0.55f
    val left = center.x - width / 2
    val top = center.y - height / 2
    drawRoundRect(
        color = color,
        topLeft = Offset(left + width * 0.06f, top + height * 0.36f),
        size = Size(width * 0.9f, height * 0.58f),
        cornerRadius =
            androidx.compose.ui.geometry
                .CornerRadius(height * 0.29f),
    )
    drawCircle(color = color, radius = width * 0.2f, center = Offset(center.x - width * 0.18f, top + height * 0.36f))
    drawCircle(color = color, radius = width * 0.25f, center = Offset(center.x + width * 0.02f, top + height * 0.2f))
    drawCircle(color = color, radius = width * 0.15f, center = Offset(center.x + width * 0.26f, top + height * 0.38f))
}

private fun DrawScope.drawRain(
    w: Float,
    h: Float,
    color: Color,
    drops: Int,
) {
    for (i in 0 until drops) {
        val x = w * (0.34f + i * 0.09f)
        drawLine(
            color = color,
            start = Offset(x, h * 0.66f),
            end = Offset(x - w * 0.025f, h * 0.8f),
            strokeWidth = w * 0.025f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawSnow(
    w: Float,
    h: Float,
    color: Color,
) {
    for (i in 0 until 5) {
        val x = w * (0.32f + i * 0.09f)
        val y = h * (if (i % 2 == 0) 0.7f else 0.8f)
        drawCircle(color = color, radius = w * 0.02f, center = Offset(x, y))
    }
}

private fun DrawScope.drawFogLines(
    w: Float,
    h: Float,
) {
    val color = Color(0xFFB8C4D0)
    for (i in 0 until 3) {
        val y = h * (0.65f + i * 0.09f)
        drawLine(
            color = color,
            start = Offset(w * 0.22f, y),
            end = Offset(w * (0.78f - i * 0.08f), y),
            strokeWidth = w * 0.025f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawLightning(
    w: Float,
    h: Float,
) {
    val path =
        Path().apply {
            moveTo(w * 0.53f, h * 0.58f)
            lineTo(w * 0.44f, h * 0.76f)
            lineTo(w * 0.52f, h * 0.76f)
            lineTo(w * 0.47f, h * 0.9f)
            lineTo(w * 0.6f, h * 0.69f)
            lineTo(w * 0.52f, h * 0.69f)
            close()
        }
    drawPath(path, color = Color(0xFFF6C544))
}
