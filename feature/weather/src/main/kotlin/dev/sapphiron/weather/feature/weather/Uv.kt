package dev.sapphiron.weather.feature.weather

import androidx.annotation.StringRes
import kotlin.math.roundToInt

internal enum class UvLevel {
    LOW,
    MODERATE,
    HIGH,
    VERY_HIGH,
    EXTREME,
}

internal fun uvValue(value: Double): String = value.roundToInt().coerceAtLeast(0).toString()

internal fun uvLevel(value: Double): UvLevel =
    when (value.roundToInt().coerceAtLeast(0)) {
        in 0..2 -> UvLevel.LOW
        in 3..5 -> UvLevel.MODERATE
        in 6..7 -> UvLevel.HIGH
        in 8..10 -> UvLevel.VERY_HIGH
        else -> UvLevel.EXTREME
    }

@StringRes
internal fun UvLevel.labelRes(): Int =
    when (this) {
        UvLevel.LOW -> R.string.uv_low
        UvLevel.MODERATE -> R.string.uv_moderate
        UvLevel.HIGH -> R.string.uv_high
        UvLevel.VERY_HIGH -> R.string.uv_very_high
        UvLevel.EXTREME -> R.string.uv_extreme
    }
