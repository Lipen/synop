package dev.sapphiron.weather.feature.surfaces

import dev.sapphiron.weather.domain.model.WeatherCondition

internal fun weatherConditionIcon(
    condition: WeatherCondition,
    isDay: Boolean,
): Int =
    when (condition) {
        WeatherCondition.CLEAR, WeatherCondition.MAINLY_CLEAR -> {
            if (isDay) R.drawable.ic_stat_clear else R.drawable.ic_stat_night
        }

        WeatherCondition.PARTLY_CLOUDY -> {
            if (isDay) R.drawable.ic_stat_weather else R.drawable.ic_stat_night
        }

        WeatherCondition.DRIZZLE, WeatherCondition.FREEZING_DRIZZLE,
        WeatherCondition.RAIN, WeatherCondition.FREEZING_RAIN,
        WeatherCondition.RAIN_SHOWERS,
        -> {
            R.drawable.ic_stat_rain
        }

        WeatherCondition.SNOW, WeatherCondition.SNOW_SHOWERS -> {
            R.drawable.ic_stat_snow
        }

        WeatherCondition.THUNDERSTORM -> {
            R.drawable.ic_stat_thunder
        }

        WeatherCondition.OVERCAST, WeatherCondition.FOG, WeatherCondition.UNKNOWN -> {
            R.drawable.ic_stat_weather
        }
    }
