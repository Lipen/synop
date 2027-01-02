package dev.sapphiron.weather.feature.weather

import dev.sapphiron.weather.domain.model.HourlyPoint
import java.time.Duration
import java.time.Instant
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin

internal enum class ComfortZone {
    DRY,
    COMFORTABLE,
    HUMID,
    STUFFY,
}

internal fun comfortZone(dewPointC: Double): ComfortZone =
    when {
        dewPointC < 10.0 -> ComfortZone.DRY
        dewPointC < 16.0 -> ComfortZone.COMFORTABLE
        dewPointC < 21.0 -> ComfortZone.HUMID
        else -> ComfortZone.STUFFY
    }

internal enum class PressureTrend {
    RISING,
    FALLING,
    STEADY,
}

internal fun pressureTrend(
    hours: List<HourlyPoint>,
    pressureHpa: Double,
    at: Instant,
): PressureTrend {
    val threeHoursAgo = at.minus(Duration.ofHours(3))
    val earlier =
        hours
            .filter { !it.time.isAfter(at) && !it.time.isBefore(threeHoursAgo) }
            .minByOrNull { it.time }
            ?: return PressureTrend.STEADY
    val delta = pressureHpa - earlier.pressureHpa
    return when {
        delta >= PRESSURE_TREND_THRESHOLD_HPA -> PressureTrend.RISING
        delta <= -PRESSURE_TREND_THRESHOLD_HPA -> PressureTrend.FALLING
        else -> PressureTrend.STEADY
    }
}

internal fun nearestPrecipitationHour(
    hours: List<HourlyPoint>,
    now: Instant,
): HourlyPoint? =
    hours
        .filter { it.time.plusSeconds(3_600).isAfter(now) && it.precipMm > PRECIPITATION_THRESHOLD_MM }
        .minByOrNull { it.time }

internal fun uvFraction(value: Double): Float = (value.coerceIn(0.0, 12.0) / 12.0).toFloat()

internal fun pressureFraction(hpa: Double): Float =
    ((hpa.coerceIn(PRESSURE_MIN_HPA, PRESSURE_MAX_HPA) - PRESSURE_MIN_HPA) / (PRESSURE_MAX_HPA - PRESSURE_MIN_HPA))
        .toFloat()

internal fun humidityFraction(percent: Int): Float = (percent.coerceIn(0, 100) / 100f)

internal fun cloudFraction(percent: Int): Float = (percent.coerceIn(0, 100) / 100f)

internal fun hourIndexAtFraction(
    fraction: Float,
    count: Int,
): Int {
    if (count <= 0) return 0
    return (fraction.coerceIn(0f, 0.9999f) * count).toInt().coerceIn(0, count - 1)
}

internal fun hoursAround(
    hours: List<HourlyPoint>,
    anchor: Instant,
    beforeHours: Int = 6,
    afterHours: Int = 18,
): List<HourlyPoint> {
    if (hours.isEmpty()) return emptyList()
    val from = anchor.minus(Duration.ofHours(beforeHours.toLong()))
    val to = anchor.plus(Duration.ofHours(afterHours.toLong()))
    return hours.filter { !it.time.isBefore(from) && !it.time.isAfter(to) }.ifEmpty { hours.take(24) }
}

internal fun nextHours(
    hours: List<HourlyPoint>,
    anchor: Instant,
    count: Int,
): List<HourlyPoint> =
    hours
        .filter { it.time.plusSeconds(3_600).isAfter(anchor) }
        .take(count)
        .ifEmpty { hours.takeLast(count) }

internal fun uvProtectionRange(
    hours: List<HourlyPoint>,
    dayStart: Instant,
    dayEnd: Instant,
): Pair<Instant, Instant>? {
    val protectedHours =
        hours.filter {
            !it.time.isBefore(dayStart) &&
                it.time.isBefore(dayEnd) &&
                (it.uvIndex ?: 0.0) >= UV_PROTECTION_THRESHOLD
        }
    if (protectedHours.isEmpty()) return null
    return protectedHours.minBy { it.time }.time to protectedHours.maxBy { it.time }.time
}

internal enum class SunPhase {
    BEFORE_SUNRISE,
    DAY,
    AFTER_SUNSET,
}

internal data class SunCountdown(
    val phase: SunPhase,
    val progress: Float,
    val remaining: Duration?,
)

internal fun sunCountdown(
    sunrise: Instant,
    sunset: Instant,
    nextSunrise: Instant?,
    now: Instant,
): SunCountdown {
    val total = Duration.between(sunrise, sunset).toMillis()
    return when {
        now.isBefore(sunrise) -> {
            SunCountdown(
                phase = SunPhase.BEFORE_SUNRISE,
                progress = 0f,
                remaining = Duration.between(now, sunrise),
            )
        }

        !now.isBefore(sunset) -> {
            SunCountdown(
                phase = SunPhase.AFTER_SUNSET,
                progress = 1f,
                remaining = nextSunrise?.let { Duration.between(now, it) },
            )
        }

        else -> {
            val fraction = if (total > 0) ((now.toEpochMilli() - sunrise.toEpochMilli()).toFloat() / total) else 0f
            SunCountdown(
                phase = SunPhase.DAY,
                progress = fraction.coerceIn(0f, 1f),
                remaining = Duration.between(now, sunset),
            )
        }
    }
}

internal fun sunTimeAtFraction(
    sunrise: Instant,
    sunset: Instant,
    fraction: Float,
): Instant {
    val total = Duration.between(sunrise, sunset).toMillis()
    val offset = (total * fraction.coerceIn(0f, 1f)).toLong()
    return sunrise.plusMillis(offset)
}

internal fun windLevel(ms: Double): WindLevel =
    when {
        ms < 1.0 -> WindLevel.CALM
        ms < 5.0 -> WindLevel.LIGHT
        ms < 10.0 -> WindLevel.MODERATE
        else -> WindLevel.STRONG
    }

internal fun windFlowDegrees(fromDegrees: Int): Float {
    val normalized = ((fromDegrees % 360) + 360) % 360
    return ((normalized + 180) % 360).toFloat()
}

internal enum class WindLevel {
    CALM,
    LIGHT,
    MODERATE,
    STRONG,
}

internal fun formatDurationMinutes(minutes: Long): Pair<Long, Long> {
    val safe = abs(minutes).coerceAtLeast(0)
    return safe / 60 to safe % 60
}

internal data class CloudCluster(
    val x: Float,
    val y: Float,
    val scale: Float,
    val tone: Float,
    val seed: Int,
)

internal fun cloudNoise(
    seed: Int,
    index: Int,
): Float {
    val value = sin(seed * 12.9898 + index * 78.233) * 43758.5453
    return (value - floor(value)).toFloat()
}

internal fun cloudClusters(
    cover: Float,
    hourSeed: Int,
): List<CloudCluster> {
    val safeCover = cover.coerceIn(0f, 1f)
    if (safeCover <= 0f) return emptyList()
    val baseSeed = 733
    val drift = ((Math.floorMod(hourSeed, 24)) / 24f - 0.5f) * 0.03f
    val clusters = ArrayList<CloudCluster>(4)
    for (i in 0 until 4) {
        val visibility = ((safeCover - (0.05f + i * 0.15f)) / 0.20f).coerceIn(0f, 1f)
        if (visibility <= 0f) continue
        val x =
            ((i + 0.5f) / 4f + (cloudNoise(baseSeed, i + 120) - 0.5f) * 0.12f + drift)
                .coerceIn(0.1f, 0.9f)
        val y = 0.34f + cloudNoise(baseSeed, i + 160) * 0.24f
        val scale = (0.5f + cloudNoise(baseSeed, i + 200) * 0.35f) * (0.7f + 0.35f * visibility)
        val tone = 0.62f + 0.30f * visibility
        clusters += CloudCluster(x, y, scale, tone, baseSeed + i * 31 + 500)
    }
    return clusters
}

private const val PRESSURE_TREND_THRESHOLD_HPA = 1.0
private const val PRECIPITATION_THRESHOLD_MM = 0.05
private const val PRESSURE_MIN_HPA = 960.0
private const val PRESSURE_MAX_HPA = 1060.0
private const val UV_PROTECTION_THRESHOLD = 3.0
