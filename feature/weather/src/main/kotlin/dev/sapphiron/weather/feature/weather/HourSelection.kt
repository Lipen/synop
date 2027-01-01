package dev.sapphiron.weather.feature.weather

import dev.sapphiron.weather.domain.model.HourlyPoint
import kotlin.math.abs

internal fun nearestHourIndex(
    hours: List<HourlyPoint>,
    timeMillis: Long?,
): Int? {
    if (timeMillis == null || hours.isEmpty()) {
        return null
    }
    var bestIndex = 0
    var bestDistance = Long.MAX_VALUE
    hours.forEachIndexed { index, hour ->
        val distance = abs(hour.time.toEpochMilli() - timeMillis)
        if (distance < bestDistance) {
            bestDistance = distance
            bestIndex = index
        }
    }
    return bestIndex
}
