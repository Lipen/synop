@file:UseSerializers(InstantEpochMillisSerializer::class, LocalDateIsoSerializer::class)

package dev.sapphiron.weather.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.Instant
import java.time.LocalDate

@Serializable
data class WeatherSnapshot(
    val locationId: String,
    val fetchedAt: Instant,
    val headlineModel: String,
    val current: CurrentWeather,
    val hourly: List<HourlyPoint>,
    val daily: List<DailyForecast>,
    val seasonal: List<SeasonalDay> = emptyList(),
)

@Serializable
data class SeasonalDay(
    val date: LocalDate,
    val tempMinC: Double,
    val tempMaxC: Double,
    val precipSumMm: Double,
)

@Serializable
data class CurrentWeather(
    val time: Instant,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val condition: WeatherCondition,
    val isDay: Boolean,
    val humidityPercent: Int,
    val dewPointC: Double,
    val pressureHpa: Double,
    val windMs: Double,
    val windDirDeg: Int,
    val windGustMs: Double,
    val cloudCoverPercent: Int,
    val precipitationMm: Double,
    val uvIndex: Double? = null,
)

@Serializable
data class HourlyPoint(
    val time: Instant,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val condition: WeatherCondition,
    val isDay: Boolean,
    val humidityPercent: Int,
    val dewPointC: Double,
    val pressureHpa: Double,
    val precipProbabilityPercent: Int?,
    val precipMm: Double,
    val windMs: Double,
    val windDirDeg: Int,
    val windGustMs: Double,
    val cloudCoverPercent: Int,
    val uvIndex: Double? = null,
)

@Serializable
data class DailyForecast(
    val date: LocalDate,
    val condition: WeatherCondition,
    val tempMinC: Double,
    val tempMaxC: Double,
    val precipSumMm: Double,
    val precipProbabilityMax: Int?,
    val windMaxMs: Double,
    val windGustMaxMs: Double,
    val windDirDeg: Int,
    val feelsLikeMaxC: Double? = null,
    val feelsLikeMinC: Double? = null,
    val uvIndexMax: Double? = null,
    val precipHours: Double? = null,
    val sunrise: Instant? = null,
    val sunset: Instant? = null,
)
