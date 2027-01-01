package dev.sapphiron.weather.core.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class OpenMeteoResponse(
    val current: OpenMeteoCurrentDto,
    val hourly: OpenMeteoHourlyDto,
    val daily: OpenMeteoDailyDto,
)

@Serializable
internal data class OpenMeteoCurrentDto(
    val time: String,
    @SerialName("temperature_2m") val temperature2m: Double,
    @SerialName("apparent_temperature") val apparentTemperature: Double,
    @SerialName("relative_humidity_2m") val relativeHumidity2m: Int,
    @SerialName("dew_point_2m") val dewPoint2m: Double,
    @SerialName("pressure_msl") val pressureMsl: Double,
    @SerialName("wind_speed_10m") val windSpeed10m: Double,
    @SerialName("wind_direction_10m") val windDirection10m: Int,
    @SerialName("wind_gusts_10m") val windGusts10m: Double,
    @SerialName("cloud_cover") val cloudCover: Int,
    val precipitation: Double,
    @SerialName("weather_code") val weatherCode: Int,
    @SerialName("is_day") val isDay: Int,
)

@Serializable
internal data class OpenMeteoHourlyDto(
    val time: List<String>,
    @SerialName("temperature_2m") val temperature2m: List<Double?>,
    @SerialName("apparent_temperature") val apparentTemperature: List<Double?>,
    @SerialName("relative_humidity_2m") val relativeHumidity2m: List<Int?>,
    @SerialName("dew_point_2m") val dewPoint2m: List<Double?>,
    @SerialName("pressure_msl") val pressureMsl: List<Double?>,
    @SerialName("precipitation_probability") val precipitationProbability: List<Int?>,
    val precipitation: List<Double?>,
    @SerialName("weather_code") val weatherCode: List<Int?>,
    @SerialName("cloud_cover") val cloudCover: List<Int?>,
    @SerialName("wind_speed_10m") val windSpeed10m: List<Double?>,
    @SerialName("wind_direction_10m") val windDirection10m: List<Int?>,
    @SerialName("wind_gusts_10m") val windGusts10m: List<Double?>,
    @SerialName("is_day") val isDay: List<Int?>,
    @SerialName("uv_index") val uvIndex: List<Double?> = emptyList(),
)

@Serializable
internal data class OpenMeteoDailyDto(
    val time: List<String>,
    @SerialName("weather_code") val weatherCode: List<Int?>,
    @SerialName("temperature_2m_max") val temperatureMax: List<Double?>,
    @SerialName("temperature_2m_min") val temperatureMin: List<Double?>,
    @SerialName("apparent_temperature_max") val apparentTemperatureMax: List<Double?> = emptyList(),
    @SerialName("apparent_temperature_min") val apparentTemperatureMin: List<Double?> = emptyList(),
    @SerialName("precipitation_sum") val precipitationSum: List<Double?>,
    @SerialName("precipitation_hours") val precipitationHours: List<Double?> = emptyList(),
    @SerialName("precipitation_probability_max") val precipitationProbabilityMax: List<Int?>,
    @SerialName("wind_speed_10m_max") val windSpeedMax: List<Double?>,
    @SerialName("wind_gusts_10m_max") val windGustsMax: List<Double?>,
    @SerialName("wind_direction_10m_dominant") val windDirectionDominant: List<Int?>,
    @SerialName("uv_index_max") val uvIndexMax: List<Double?> = emptyList(),
    val sunrise: List<String> = emptyList(),
    val sunset: List<String> = emptyList(),
)

@Serializable
internal data class OpenMeteoGeocodingResponse(
    val results: List<OpenMeteoGeocodingResultDto> = emptyList(),
)

@Serializable
internal data class OpenMeteoGeocodingResultDto(
    val id: Long? = null,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String? = null,
    val country: String? = null,
    val admin1: String? = null,
    @SerialName("country_code") val countryCode: String? = null,
)

@Serializable
internal data class OpenMeteoSeasonalResponse(
    val daily: OpenMeteoSeasonalDailyDto,
)

@Serializable
internal data class OpenMeteoSeasonalDailyDto(
    val time: List<String>,
    @SerialName("temperature_2m_max") val temperatureMax: List<Double?> = emptyList(),
    @SerialName("temperature_2m_min") val temperatureMin: List<Double?> = emptyList(),
    @SerialName("precipitation_sum") val precipitationSum: List<Double?> = emptyList(),
)
