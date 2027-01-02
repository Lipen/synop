package dev.sapphiron.weather.core.ui

import android.content.Context
import dev.sapphiron.weather.domain.model.WeatherCondition
import dev.sapphiron.weather.domain.settings.PrecipUnit
import dev.sapphiron.weather.domain.settings.PressureUnit
import dev.sapphiron.weather.domain.settings.TemperatureUnit
import dev.sapphiron.weather.domain.settings.WindUnit
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object WeatherFormat {
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

    private fun locale(context: Context): Locale = context.resources.configuration.locales[0]

    fun condition(
        context: Context,
        condition: WeatherCondition,
    ): String =
        context.getString(
            when (condition) {
                WeatherCondition.CLEAR -> R.string.condition_clear
                WeatherCondition.MAINLY_CLEAR -> R.string.condition_mainly_clear
                WeatherCondition.PARTLY_CLOUDY -> R.string.condition_partly_cloudy
                WeatherCondition.OVERCAST -> R.string.condition_overcast
                WeatherCondition.FOG -> R.string.condition_fog
                WeatherCondition.DRIZZLE -> R.string.condition_drizzle
                WeatherCondition.FREEZING_DRIZZLE -> R.string.condition_freezing_drizzle
                WeatherCondition.RAIN -> R.string.condition_rain
                WeatherCondition.FREEZING_RAIN -> R.string.condition_freezing_rain
                WeatherCondition.SNOW -> R.string.condition_snow
                WeatherCondition.RAIN_SHOWERS -> R.string.condition_rain_showers
                WeatherCondition.SNOW_SHOWERS -> R.string.condition_snow_showers
                WeatherCondition.THUNDERSTORM -> R.string.condition_thunderstorm
                WeatherCondition.UNKNOWN -> R.string.condition_unknown
            },
        )

    fun temperatureShort(
        context: Context,
        celsius: Double,
        unit: TemperatureUnit,
        signed: Boolean = false,
    ): String {
        val value = convertTemperature(celsius, unit)
        val rounded = Math.round(value)
        val text = String.format(locale(context), "%d°", rounded)
        return if (signed && rounded > 0) "+$text" else text
    }

    fun temperatureTick(
        context: Context,
        celsius: Double,
        unit: TemperatureUnit,
    ): String {
        val value = convertTemperature(celsius, unit)
        return String.format(locale(context), "%.0f°", value)
    }

    fun temperatureExact(
        context: Context,
        celsius: Double,
        unit: TemperatureUnit,
    ): String {
        val value = convertTemperature(celsius, unit)
        return String.format(locale(context), "%.1f°", value)
    }

    fun temperature(
        context: Context,
        celsius: Double,
        unit: TemperatureUnit,
    ): String {
        val value = convertTemperature(celsius, unit)
        val symbol =
            context.getString(
                if (unit == TemperatureUnit.CELSIUS) R.string.unit_celsius else R.string.unit_fahrenheit,
            )
        return String.format(locale(context), "%.1f\u00A0%s", value, symbol)
    }

    fun temperatureRange(
        context: Context,
        minC: Double,
        maxC: Double,
        unit: TemperatureUnit,
        signed: Boolean = false,
        withUnit: Boolean = true,
    ): String {
        val min = convertTemperature(minC, unit)
        val max = convertTemperature(maxC, unit)
        val symbol =
            context.getString(
                if (unit == TemperatureUnit.CELSIUS) R.string.unit_celsius else R.string.unit_fahrenheit,
            )
        val suffix = if (withUnit) "\u00A0$symbol" else "°"
        if (!signed) {
            return String.format(locale(context), "%.0f…%.0f%s", min, max, suffix)
        }
        val minRounded = Math.round(min).toInt()
        val maxRounded = Math.round(max).toInt()
        val minText = if (minRounded > 0) "+$minRounded" else minRounded.toString()
        val maxText = if (maxRounded > 0) "+$maxRounded" else maxRounded.toString()
        return String.format(locale(context), "%s…%s%s", minText, maxText, suffix)
    }

    fun wind(
        context: Context,
        metersPerSecond: Double,
        unit: WindUnit,
    ): String {
        val value =
            when (unit) {
                WindUnit.MS -> metersPerSecond
                WindUnit.KMH -> metersPerSecond * 3.6
                WindUnit.MPH -> metersPerSecond * 2.23694
            }
        val symbol =
            context.getString(
                when (unit) {
                    WindUnit.MS -> R.string.unit_ms
                    WindUnit.KMH -> R.string.unit_kmh
                    WindUnit.MPH -> R.string.unit_mph
                },
            )
        return String.format(locale(context), "%.1f\u00A0%s", value, symbol)
    }

    fun pressure(
        context: Context,
        hpa: Double,
        unit: PressureUnit,
    ): String {
        val value = if (unit == PressureUnit.MMHG) hpa * 0.75006 else hpa
        return String.format(locale(context), "%.0f\u00A0%s", value, pressureUnit(context, unit))
    }

    fun pressureTick(
        context: Context,
        hpa: Double,
        unit: PressureUnit,
    ): String {
        val value = if (unit == PressureUnit.MMHG) hpa * 0.75006 else hpa
        return String.format(locale(context), "%.0f", value)
    }

    fun pressureUnit(
        context: Context,
        unit: PressureUnit,
    ): String =
        context.getString(
            if (unit == PressureUnit.MMHG) R.string.unit_mmhg else R.string.unit_hpa,
        )

    fun pressureRange(
        context: Context,
        minHpa: Double,
        maxHpa: Double,
        unit: PressureUnit,
    ): String =
        String.format(
            locale(context),
            "%s…%s\u00A0%s",
            pressureTick(context, minHpa, unit),
            pressureTick(context, maxHpa, unit),
            pressureUnit(context, unit),
        )

    fun precipitation(
        context: Context,
        millimeters: Double,
        unit: PrecipUnit,
    ): String {
        val value = if (unit == PrecipUnit.INCH) millimeters / 25.4 else millimeters
        return String.format(locale(context), "%.1f\u00A0%s", value, precipitationUnit(context, unit))
    }

    fun precipitationTick(
        context: Context,
        millimeters: Double,
        unit: PrecipUnit,
    ): String {
        val value = if (unit == PrecipUnit.INCH) millimeters / 25.4 else millimeters
        val pattern = if (unit == PrecipUnit.INCH) "%.2f" else "%.1f"
        return String.format(locale(context), pattern, value)
    }

    fun precipitationUnit(
        context: Context,
        unit: PrecipUnit,
    ): String =
        context.getString(
            if (unit == PrecipUnit.INCH) R.string.unit_inch else R.string.unit_mm,
        )

    fun windDirection(
        context: Context,
        degrees: Int,
    ): String {
        val directions = context.resources.getStringArray(R.array.wind_directions)
        val normalized = ((degrees % 360) + 360) % 360
        val index = ((normalized + 22) / 45) % directions.size
        return directions[index]
    }

    fun time(
        instant: Instant,
        zone: ZoneId,
    ): String = timeFormatter.format(instant.atZone(zone))

    fun hourShort(
        context: Context,
        instant: Instant,
        zone: ZoneId,
    ): String = context.getString(R.string.hour_short, instant.atZone(zone).hour)

    fun hourShort(
        context: Context,
        hour: Int,
    ): String = context.getString(R.string.hour_short, hour)

    fun coordinates(
        context: Context,
        latitude: Double,
        longitude: Double,
    ): String {
        val latDirection =
            context.getString(
                if (latitude >= 0) R.string.coordinate_north else R.string.coordinate_south,
            )
        val lonDirection =
            context.getString(
                if (longitude >= 0) R.string.coordinate_east else R.string.coordinate_west,
            )
        return String.format(
            locale(context),
            "%.3f°\u00A0%s, %.3f°\u00A0%s",
            kotlin.math.abs(latitude),
            latDirection,
            kotlin.math.abs(longitude),
            lonDirection,
        )
    }

    fun dateShort(
        context: Context,
        date: LocalDate,
    ): String = DateTimeFormatter.ofPattern("d MMM", locale(context)).format(date)

    fun dateLabel(
        context: Context,
        date: LocalDate,
    ): String = DateTimeFormatter.ofPattern("d MMMM", locale(context)).format(date)

    fun widgetDateLabel(
        context: Context,
        date: LocalDate,
    ): String {
        val locale = locale(context)
        val formatted = DateTimeFormatter.ofPattern("EEE, d MMM", locale).format(date)
        val separator = formatted.indexOf(',')
        if (separator <= 0) {
            return formatted
        }
        return formatted.substring(0, separator).uppercase(locale) + formatted.substring(separator)
    }

    fun dayLabel(
        context: Context,
        date: LocalDate,
        today: LocalDate,
        zone: ZoneId,
        fullWeekday: Boolean = false,
    ): String =
        when (date) {
            today.minusDays(1) -> {
                context.getString(R.string.yesterday)
            }

            today -> {
                context.getString(R.string.today)
            }

            today.plusDays(1) -> {
                context.getString(R.string.tomorrow)
            }

            else -> {
                val locale = locale(context)
                val pattern = if (fullWeekday) "EEEE" else "EEE"
                DateTimeFormatter
                    .ofPattern(pattern, locale)
                    .format(date.atStartOfDay(zone))
                    .replaceFirstChar { character ->
                        if (character.isLowerCase()) character.titlecase(locale) else character.toString()
                    }
            }
        }

    fun updatedAt(
        context: Context,
        instant: Instant,
        zone: ZoneId,
        now: Instant,
    ): String = context.getString(R.string.updated_at, time(instant, zone), updatedAgo(context, instant, now))

    fun updatedAgo(
        context: Context,
        instant: Instant,
        now: Instant,
    ): String {
        val seconds = maxOf(0L, Duration.between(instant, now).seconds)
        return when {
            seconds < 3 -> context.getString(R.string.updated_just_now)
            seconds < 60 -> context.getString(R.string.updated_seconds_ago, seconds)
            seconds < 3_600 -> context.getString(R.string.updated_minutes_ago, seconds / 60)
            seconds < 86_400 -> context.getString(R.string.updated_hours_ago, seconds / 3_600)
            else -> context.getString(R.string.updated_days_ago, seconds / 86_400)
        }
    }

    fun dataAttribution(context: Context): String = context.getString(R.string.data_attribution)

    private fun convertTemperature(
        celsius: Double,
        unit: TemperatureUnit,
    ): Double = if (unit == TemperatureUnit.FAHRENHEIT) celsius * 9 / 5 + 32 else celsius
}
