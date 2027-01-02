package dev.sapphiron.weather.domain.model

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class WeatherSerializationTest {
    @Test
    fun roundTripsSnapshotWithInstantsAndLocalDates() {
        val snapshot =
            WeatherSnapshot(
                locationId = "default-spb",
                fetchedAt = Instant.parse("2027-01-01T01:30:00Z"),
                headlineModel = "best_match",
                current =
                    CurrentWeather(
                        time = Instant.parse("2027-01-01T01:30:00Z"),
                        temperatureC = 4.1,
                        feelsLikeC = -0.7,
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
                        uvIndex = 0.0,
                    ),
                hourly =
                    listOf(
                        HourlyPoint(
                            time = Instant.parse("2027-01-01T01:00:00Z"),
                            temperatureC = 4.0,
                            feelsLikeC = -0.8,
                            condition = WeatherCondition.DRIZZLE,
                            isDay = false,
                            humidityPercent = 89,
                            dewPointC = 2.4,
                            pressureHpa = 999.0,
                            precipProbabilityPercent = 40,
                            precipMm = 0.1,
                            windMs = 6.0,
                            windDirDeg = 170,
                            windGustMs = 11.0,
                            cloudCoverPercent = 100,
                            uvIndex = 0.4,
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
                            feelsLikeMaxC = 1.0,
                            feelsLikeMinC = -2.0,
                            uvIndexMax = 0.6,
                            precipHours = 12.0,
                            sunrise = Instant.parse("2027-01-01T07:00:00Z"),
                            sunset = Instant.parse("2027-01-01T13:03:00Z"),
                        ),
                    ),
                seasonal =
                    listOf(
                        SeasonalDay(
                            date = LocalDate.parse("2027-01-02"),
                            tempMinC = -3.0,
                            tempMaxC = 2.0,
                            precipSumMm = 1.2,
                        ),
                    ),
            )
        val encoded = json.encodeToString(WeatherSnapshot.serializer(), snapshot)
        val decoded = json.decodeFromString(WeatherSnapshot.serializer(), encoded)
        assertEquals(snapshot, decoded)
    }

    @Test
    fun decodesLegacySnapshotWithoutUvAndDailyDetailFields() {
        val raw = checkNotNull(javaClass.getResource("/fixtures/weather_snapshot_legacy.json")).readText()
        val decoded = lenientJson.decodeFromString(WeatherSnapshot.serializer(), raw)

        assertEquals("default-spb", decoded.locationId)
        assertEquals(4.1, decoded.current.temperatureC, 0.0001)
        assertNull(decoded.current.uvIndex)
        assertNull(decoded.hourly.single().uvIndex)
        val day = decoded.daily.single()
        assertNull(day.feelsLikeMaxC)
        assertNull(day.feelsLikeMinC)
        assertNull(day.uvIndexMax)
        assertNull(day.precipHours)
        assertNull(day.sunrise)
        assertNull(day.sunset)
        assertTrue(decoded.seasonal.isEmpty())
    }

    private companion object {
        val json = Json { encodeDefaults = true }
        val lenientJson = Json { ignoreUnknownKeys = true }
    }
}
