package dev.sapphiron.weather.core.data.network

import dev.sapphiron.weather.domain.model.CurrentWeather
import dev.sapphiron.weather.domain.model.DailyForecast
import dev.sapphiron.weather.domain.model.HourlyPoint
import dev.sapphiron.weather.domain.model.Location
import dev.sapphiron.weather.domain.model.LocationSearchResult
import dev.sapphiron.weather.domain.model.WeatherCondition
import dev.sapphiron.weather.domain.model.WeatherSnapshot
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

private const val HISTORY_HOURS = 6

internal fun OpenMeteoResponse.toWeatherSnapshot(
    location: Location,
    fetchedAt: Instant,
): WeatherSnapshot {
    val zone = ZoneId.of(location.timezone)
    val currentTime = parseLocalDateTime(current.time, zone)
    val currentHour = currentTime.truncatedTo(ChronoUnit.HOURS)
    val currentDate = currentTime.atZone(zone).toLocalDate()
    val hourlyPoints = mapHourly(zone)
    val currentUvIndex = hourlyPoints.firstOrNull { it.time == currentHour }?.uvIndex
    val dailyPoints = mapDaily().filter { !it.date.isBefore(currentDate) }.take(5)
    return WeatherSnapshot(
        locationId = location.id,
        fetchedAt = fetchedAt,
        headlineModel = "best_match",
        current =
            CurrentWeather(
                time = currentTime,
                temperatureC = current.temperature2m,
                feelsLikeC = current.apparentTemperature,
                condition = WeatherCondition.fromWmo(current.weatherCode),
                isDay = current.isDay == 1,
                humidityPercent = current.relativeHumidity2m,
                dewPointC = current.dewPoint2m,
                pressureHpa = current.pressureMsl,
                windMs = current.windSpeed10m,
                windDirDeg = current.windDirection10m,
                windGustMs = current.windGusts10m,
                cloudCoverPercent = current.cloudCover,
                precipitationMm = current.precipitation,
                uvIndex = currentUvIndex,
            ),
        hourly =
            hourlyPoints.filter {
                !it.time.isBefore(currentHour.minusSeconds(HISTORY_HOURS * 3600L))
            },
        daily = dailyPoints,
    )
}

private fun OpenMeteoResponse.mapHourly(zone: ZoneId): List<HourlyPoint> {
    val count = hourly.time.size
    require(
        listOf(
            hourly.temperature2m,
            hourly.apparentTemperature,
            hourly.relativeHumidity2m,
            hourly.dewPoint2m,
            hourly.pressureMsl,
            hourly.precipitationProbability,
            hourly.precipitation,
            hourly.weatherCode,
            hourly.cloudCover,
            hourly.windSpeed10m,
            hourly.windDirection10m,
            hourly.windGusts10m,
            hourly.isDay,
            hourly.uvIndex,
        ).all { it.size == count },
    ) { "Open-Meteo hourly arrays have different lengths" }
    return List(count) { index ->
        HourlyPoint(
            time = parseLocalDateTime(hourly.time[index], zone),
            temperatureC = hourly.temperature2m[index],
            feelsLikeC = hourly.apparentTemperature[index],
            condition = WeatherCondition.fromWmo(hourly.weatherCode[index]),
            isDay = hourly.isDay[index] == 1,
            humidityPercent = hourly.relativeHumidity2m[index],
            dewPointC = hourly.dewPoint2m[index],
            pressureHpa = hourly.pressureMsl[index],
            precipProbabilityPercent = hourly.precipitationProbability[index],
            precipMm = hourly.precipitation[index],
            windMs = hourly.windSpeed10m[index],
            windDirDeg = hourly.windDirection10m[index],
            windGustMs = hourly.windGusts10m[index],
            cloudCoverPercent = hourly.cloudCover[index],
            uvIndex = hourly.uvIndex[index],
        )
    }
}

private fun OpenMeteoResponse.mapDaily(): List<DailyForecast> {
    val count = daily.time.size
    require(
        listOf(
            daily.weatherCode,
            daily.temperatureMax,
            daily.temperatureMin,
            daily.apparentTemperatureMax,
            daily.apparentTemperatureMin,
            daily.precipitationSum,
            daily.precipitationHours,
            daily.precipitationProbabilityMax,
            daily.windSpeedMax,
            daily.windGustsMax,
            daily.windDirectionDominant,
            daily.uvIndexMax,
        ).all { it.size == count },
    ) { "Open-Meteo daily arrays have different lengths" }
    return List(count) { index ->
        DailyForecast(
            date = LocalDate.parse(daily.time[index]),
            condition = WeatherCondition.fromWmo(daily.weatherCode[index]),
            tempMinC = daily.temperatureMin[index],
            tempMaxC = daily.temperatureMax[index],
            precipSumMm = daily.precipitationSum[index],
            precipProbabilityMax = daily.precipitationProbabilityMax[index],
            windMaxMs = daily.windSpeedMax[index],
            windGustMaxMs = daily.windGustsMax[index],
            windDirDeg = daily.windDirectionDominant[index],
            feelsLikeMaxC = daily.apparentTemperatureMax[index],
            feelsLikeMinC = daily.apparentTemperatureMin[index],
            uvIndexMax = daily.uvIndexMax[index],
            precipHours = daily.precipitationHours[index],
        )
    }
}

private fun parseLocalDateTime(
    value: String,
    zone: ZoneId,
): Instant = LocalDateTime.parse(value).atZone(zone).toInstant()

internal fun OpenMeteoGeocodingResponse.toSearchResults(): List<LocationSearchResult> =
    results
        .map {
            LocationSearchResult(
                id = it.id,
                name = it.name,
                country = it.country,
                admin1 = it.admin1,
                latitude = it.latitude,
                longitude = it.longitude,
                timezone = it.timezone ?: "UTC",
                countryCode = it.countryCode,
            )
        }.sortedByDescending { it.countryCode == "RU" }
