package dev.sapphiron.weather.feature.surfaces.widget

import dev.sapphiron.weather.domain.model.DailyForecast
import dev.sapphiron.weather.domain.model.WeatherSnapshot
import java.time.LocalDate

internal enum class WidgetFormat { ROW, COMPACT, WIDE }

internal fun widgetFormat(
    widthDp: Float,
    heightDp: Float,
): WidgetFormat =
    when {
        heightDp < 100f -> WidgetFormat.ROW
        widthDp < 200f -> WidgetFormat.COMPACT
        else -> WidgetFormat.WIDE
    }

internal fun upcomingDays(
    snapshot: WeatherSnapshot,
    today: LocalDate,
    count: Int,
): List<DailyForecast> =
    snapshot.daily
        .filter { !it.date.isBefore(today) }
        .ifEmpty { snapshot.daily }
        .take(count)
