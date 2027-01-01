package dev.sapphiron.weather.core.data

import dev.sapphiron.weather.domain.model.CurrentWeather
import dev.sapphiron.weather.domain.model.DailyForecast
import dev.sapphiron.weather.domain.model.HourlyPoint
import dev.sapphiron.weather.domain.model.LocationSearchResult
import dev.sapphiron.weather.domain.model.WeatherCondition
import dev.sapphiron.weather.domain.model.WeatherSnapshot
import dev.sapphiron.weather.domain.provider.ForecastRequest
import dev.sapphiron.weather.domain.provider.GeocodingProvider
import dev.sapphiron.weather.domain.provider.ReverseGeocodingProvider
import dev.sapphiron.weather.domain.provider.WeatherProvider
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

internal class FakeClock(
    var now: Instant,
) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this

    override fun instant(): Instant = now

    fun advance(duration: Duration) {
        now = now.plus(duration)
    }
}

internal class FakeWeatherProvider(
    var result: Result<WeatherSnapshot>,
) : WeatherProvider {
    var calls: Int = 0
        private set

    override suspend fun fetchForecast(request: ForecastRequest): Result<WeatherSnapshot> {
        calls += 1
        return result.map { it.copy(fetchedAt = request.fetchedAt) }
    }
}

internal class FakeGeocodingProvider(
    var result: Result<List<LocationSearchResult>>,
) : GeocodingProvider {
    var calls: Int = 0
        private set
    val queries = mutableListOf<String>()
    val languages = mutableListOf<String>()

    override suspend fun search(
        query: String,
        language: String,
    ): Result<List<LocationSearchResult>> {
        calls += 1
        queries += query
        languages += language
        return result
    }
}

internal class FakeReverseGeocodingProvider(
    private val handler: (Double, Double) -> LocationSearchResult? = { _, _ -> null },
) : ReverseGeocodingProvider {
    val calls = mutableListOf<Pair<Double, Double>>()
    var failure: Throwable? = null

    override suspend fun reverse(
        latitude: Double,
        longitude: Double,
        language: String,
    ): Result<LocationSearchResult?> {
        calls += latitude to longitude
        failure?.let { return Result.failure(it) }
        return Result.success(handler(latitude, longitude))
    }
}

internal fun sampleSnapshot(
    locationId: String = "default-spb",
    fetchedAt: Instant = Instant.parse("2027-01-01T01:00:00Z"),
    temperatureC: Double = 4.1,
): WeatherSnapshot =
    WeatherSnapshot(
        locationId = locationId,
        fetchedAt = fetchedAt,
        headlineModel = "best_match",
        current =
            CurrentWeather(
                time = fetchedAt,
                temperatureC = temperatureC,
                feelsLikeC = temperatureC - 2.0,
                condition = WeatherCondition.DRIZZLE,
                isDay = false,
                humidityPercent = 89,
                dewPointC = 2.5,
                pressureHpa = 999.0,
                windMs = 6.0,
                windDirDeg = 170,
                windGustMs = 11.3,
                cloudCoverPercent = 100,
                precipitationMm = 0.03,
            ),
        hourly =
            listOf(
                HourlyPoint(
                    time = fetchedAt,
                    temperatureC = temperatureC,
                    feelsLikeC = temperatureC - 2.0,
                    condition = WeatherCondition.DRIZZLE,
                    isDay = false,
                    humidityPercent = 89,
                    dewPointC = 2.5,
                    pressureHpa = 999.0,
                    precipProbabilityPercent = 40,
                    precipMm = 0.1,
                    windMs = 6.0,
                    windDirDeg = 170,
                    windGustMs = 11.0,
                    cloudCoverPercent = 100,
                ),
            ),
        daily =
            listOf(
                DailyForecast(
                    date = LocalDate.parse("2027-01-01"),
                    condition = WeatherCondition.DRIZZLE,
                    tempMinC = 1.2,
                    tempMaxC = 4.6,
                    precipSumMm = 1.5,
                    precipProbabilityMax = 60,
                    windMaxMs = 8.0,
                    windGustMaxMs = 14.0,
                    windDirDeg = 170,
                ),
            ),
    )
