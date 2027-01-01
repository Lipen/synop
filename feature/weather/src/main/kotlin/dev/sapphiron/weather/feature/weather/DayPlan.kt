package dev.sapphiron.weather.feature.weather

import dev.sapphiron.weather.domain.model.HourlyPoint
import java.time.Duration
import java.time.ZoneId

internal data class DryWindow(
    val startHour: Int,
    val endHour: Int,
    val maxProbabilityPercent: Int?,
)

internal data class DayPlan(
    val dryWindow: DryWindow?,
    val warmestHour: Int,
    val warmestTemperatureC: Double,
    val warmestFeelsLikeC: Double,
)

private const val DRY_PROBABILITY_LIMIT = 30
private const val DRY_PRECIP_LIMIT_MM = 0.05

internal fun buildDayPlan(
    hours: List<HourlyPoint>,
    zone: ZoneId,
): DayPlan? {
    if (hours.isEmpty()) {
        return null
    }
    val warmest = hours.maxBy { it.temperatureC }
    val dryWindow = longestDryWindow(hours, zone)
    return DayPlan(
        dryWindow = dryWindow,
        warmestHour = warmest.time.atZone(zone).hour,
        warmestTemperatureC = warmest.temperatureC,
        warmestFeelsLikeC = warmest.feelsLikeC,
    )
}

private fun longestDryWindow(
    hours: List<HourlyPoint>,
    zone: ZoneId,
): DryWindow? {
    var best: DryWindow? = null
    var bestCount = 0
    var runStart: HourlyPoint? = null
    var runEnd: HourlyPoint? = null
    var runCount = 0
    var runMaxProbability: Int? = null

    fun finishRun() {
        if (runStart != null && runEnd != null && runCount > bestCount) {
            bestCount = runCount
            best =
                DryWindow(
                    startHour = runStart!!.time.atZone(zone).hour,
                    endHour = (runEnd!!.time.atZone(zone).hour + 1).coerceAtMost(24),
                    maxProbabilityPercent = runMaxProbability,
                )
        }
        runStart = null
        runEnd = null
        runCount = 0
        runMaxProbability = null
    }

    hours.forEach { hour ->
        val dry =
            (hour.precipProbabilityPercent ?: 0) <= DRY_PROBABILITY_LIMIT &&
                hour.precipMm <= DRY_PRECIP_LIMIT_MM
        val contiguous = runEnd == null || Duration.between(runEnd!!.time, hour.time).toHours() == 1L
        if (dry && contiguous) {
            if (runStart == null) {
                runStart = hour
                runCount = 0
                runMaxProbability = null
            }
            runEnd = hour
            runCount += 1
            val probability = hour.precipProbabilityPercent
            if (probability != null) {
                runMaxProbability = maxOf(runMaxProbability ?: probability, probability)
            }
        } else {
            finishRun()
            if (dry) {
                runStart = hour
                runEnd = hour
                runCount = 1
                runMaxProbability = hour.precipProbabilityPercent
            }
        }
    }
    finishRun()
    return best.takeIf { bestCount >= 2 }
}
