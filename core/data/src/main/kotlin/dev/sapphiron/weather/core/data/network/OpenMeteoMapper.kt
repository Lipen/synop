package dev.sapphiron.weather.core.data.network

import dev.sapphiron.weather.domain.model.CurrentWeather
import dev.sapphiron.weather.domain.model.DailyForecast
import dev.sapphiron.weather.domain.model.HourlyPoint
import dev.sapphiron.weather.domain.model.Location
import dev.sapphiron.weather.domain.model.LocationSearchResult
import dev.sapphiron.weather.domain.model.SeasonalDay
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
    val currentHour = currentTime.atZone(zone).truncatedTo(ChronoUnit.HOURS).toInstant()
    val currentDate = currentTime.atZone(zone).toLocalDate()
    val hourlyPoints = mapHourly(zone)
    val currentUvIndex = hourlyPoints.firstOrNull { it.time == currentHour }?.uvIndex
    val dailyPoints = mapDaily(zone).filter { !it.date.isBefore(currentDate) }.take(15)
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
        ).all { it.size == count },
    ) { "Open-Meteo hourly arrays have different lengths" }
    return (0 until count).mapNotNull { index ->
        val temperature = hourly.temperature2m[index] ?: return@mapNotNull null
        val apparent = hourly.apparentTemperature[index] ?: return@mapNotNull null
        val humidity = hourly.relativeHumidity2m[index] ?: return@mapNotNull null
        val dewPoint = hourly.dewPoint2m[index] ?: return@mapNotNull null
        val pressure = hourly.pressureMsl[index] ?: return@mapNotNull null
        val precipitation = hourly.precipitation[index] ?: return@mapNotNull null
        val weatherCode = hourly.weatherCode[index] ?: return@mapNotNull null
        val cloudCover = hourly.cloudCover[index] ?: return@mapNotNull null
        val windSpeed = hourly.windSpeed10m[index] ?: return@mapNotNull null
        val windDirection = hourly.windDirection10m[index] ?: return@mapNotNull null
        val windGusts = hourly.windGusts10m[index] ?: return@mapNotNull null
        val isDay = hourly.isDay[index] ?: return@mapNotNull null
        HourlyPoint(
            time = parseLocalDateTime(hourly.time[index], zone),
            temperatureC = temperature,
            feelsLikeC = apparent,
            condition = WeatherCondition.fromWmo(weatherCode),
            isDay = isDay == 1,
            humidityPercent = humidity,
            dewPointC = dewPoint,
            pressureHpa = pressure,
            precipProbabilityPercent = hourly.precipitationProbability[index],
            precipMm = precipitation,
            windMs = windSpeed,
            windDirDeg = windDirection,
            windGustMs = windGusts,
            cloudCoverPercent = cloudCover,
            uvIndex = hourly.uvIndex.getOrNull(index),
        )
    }
}

private fun OpenMeteoResponse.mapDaily(zone: ZoneId): List<DailyForecast> {
    val count = daily.time.size
    require(
        listOf(
            daily.weatherCode,
            daily.temperatureMax,
            daily.temperatureMin,
            daily.precipitationSum,
            daily.precipitationProbabilityMax,
            daily.windSpeedMax,
            daily.windGustsMax,
            daily.windDirectionDominant,
        ).all { it.size == count },
    ) { "Open-Meteo daily arrays have different lengths" }
    return (0 until count).mapNotNull { index ->
        val weatherCode = daily.weatherCode[index] ?: return@mapNotNull null
        val tempMax = daily.temperatureMax[index] ?: return@mapNotNull null
        val tempMin = daily.temperatureMin[index] ?: return@mapNotNull null
        val precipSum = daily.precipitationSum[index] ?: return@mapNotNull null
        val windMax = daily.windSpeedMax[index] ?: return@mapNotNull null
        val windGustMax = daily.windGustsMax[index] ?: return@mapNotNull null
        val windDir = daily.windDirectionDominant[index] ?: return@mapNotNull null
        DailyForecast(
            date = LocalDate.parse(daily.time[index]),
            condition = WeatherCondition.fromWmo(weatherCode),
            tempMinC = tempMin,
            tempMaxC = tempMax,
            precipSumMm = precipSum,
            precipProbabilityMax = daily.precipitationProbabilityMax[index],
            windMaxMs = windMax,
            windGustMaxMs = windGustMax,
            windDirDeg = windDir,
            feelsLikeMaxC = daily.apparentTemperatureMax.getOrNull(index),
            feelsLikeMinC = daily.apparentTemperatureMin.getOrNull(index),
            uvIndexMax = daily.uvIndexMax.getOrNull(index),
            precipHours = daily.precipitationHours.getOrNull(index),
            sunrise = daily.sunrise.getOrNull(index)?.let { parseLocalDateTime(it, zone) },
            sunset = daily.sunset.getOrNull(index)?.let { parseLocalDateTime(it, zone) },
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

internal fun OpenMeteoSeasonalResponse.toSeasonalDays(): List<SeasonalDay> {
    val count = daily.time.size
    require(
        listOf(
            daily.temperatureMax,
            daily.temperatureMin,
            daily.precipitationSum,
        ).all { it.size == count },
    ) { "Open-Meteo seasonal arrays have different lengths" }
    return (0 until count).mapNotNull { index ->
        val tempMax = daily.temperatureMax[index] ?: return@mapNotNull null
        val tempMin = daily.temperatureMin[index] ?: return@mapNotNull null
        val precipSum = daily.precipitationSum[index] ?: return@mapNotNull null
        SeasonalDay(
            date = LocalDate.parse(daily.time[index]),
            tempMinC = tempMin,
            tempMaxC = tempMax,
            precipSumMm = precipSum,
        )
    }
}
