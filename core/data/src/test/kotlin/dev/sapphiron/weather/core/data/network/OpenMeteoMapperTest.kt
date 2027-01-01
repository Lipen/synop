package dev.sapphiron.weather.core.data.network

import dev.sapphiron.weather.domain.model.Location
import dev.sapphiron.weather.domain.model.WeatherCondition
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class OpenMeteoMapperTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val location =
        Location(
            id = "default-spb",
            name = "Санкт-Петербург",
            country = "Россия",
            admin1 = "Санкт-Петербург",
            latitude = 59.9386,
            longitude = 30.3141,
            timezone = "Europe/Moscow",
            isPrimary = true,
            sortOrder = 0,
        )

    @Test
    fun mapsLiveForecastFixtureWithUvAndDailyDetails() {
        val response =
            json.decodeFromString(
                OpenMeteoResponse.serializer(),
                resourceText("/fixtures/open_meteo_spb.json"),
            )

        val snapshot = response.toWeatherSnapshot(location, Instant.parse("2027-01-01T00:00:00Z"))

        assertEquals("default-spb", snapshot.locationId)
        assertEquals("best_match", snapshot.headlineModel)
        assertEquals(4.0, snapshot.current.temperatureC, 0.0001)
        assertEquals(89, snapshot.current.humidityPercent)
        assertEquals(997.9, snapshot.current.pressureHpa, 0.0001)
        assertEquals(0.0, snapshot.current.uvIndex!!, 0.0001)

        assertEquals(15, snapshot.daily.size)
        assertEquals(LocalDate.parse("2027-01-01"), snapshot.daily.first().date)
        assertTrue(snapshot.daily.all { it.tempMinC <= it.tempMaxC })
        val firstDay = snapshot.daily.first()
        assertEquals(-0.4, firstDay.feelsLikeMaxC!!, 0.0001)
        assertEquals(-1.4, firstDay.feelsLikeMinC!!, 0.0001)
        assertEquals(0.05, firstDay.uvIndexMax!!, 0.0001)
        assertEquals(17.0, firstDay.precipHours!!, 0.0001)
        assertEquals(Instant.parse("2027-01-01T07:00:00Z"), firstDay.sunrise)
        assertEquals(Instant.parse("2027-01-01T13:03:00Z"), firstDay.sunset)
        assertTrue(snapshot.hourly.any { (it.uvIndex ?: 0.0) > 0.0 })
        assertTrue(snapshot.hourly.size >= 48)
        assertTrue(
            snapshot.hourly
                .first()
                .time
                .isBefore(snapshot.current.time),
        )
        assertTrue(snapshot.hourly.all { !it.time.isBefore(snapshot.current.time.minusSeconds(6 * 3600L + 3600)) })
    }

    @Test
    fun mapsLegacyForecastFixtureWithoutUvFields() {
        val response =
            json.decodeFromString(
                OpenMeteoResponse.serializer(),
                resourceText("/fixtures/open_meteo_spb_legacy.json"),
            )

        val snapshot = response.toWeatherSnapshot(location, Instant.parse("2027-01-01T00:00:00Z"))

        assertEquals(4.1, snapshot.current.temperatureC, 0.0001)
        assertNull(snapshot.current.uvIndex)
        assertTrue(snapshot.hourly.all { it.uvIndex == null })
        assertEquals(5, snapshot.daily.size)
        val firstDay = snapshot.daily.first()
        assertEquals(-0.1, firstDay.feelsLikeMaxC!!, 0.0001)
        assertEquals(-2.2, firstDay.feelsLikeMinC!!, 0.0001)
        assertNull(firstDay.uvIndexMax)
        assertNull(firstDay.precipHours)
        assertNull(firstDay.sunrise)
        assertNull(firstDay.sunset)
    }

    @Test
    fun mapsSeasonalFixtureToThirtyDays() {
        val response =
            json.decodeFromString(
                OpenMeteoSeasonalResponse.serializer(),
                resourceText("/fixtures/open_meteo_seasonal_spb.json"),
            )

        val days = response.toSeasonalDays()

        assertEquals(30, days.size)
        assertEquals(LocalDate.parse("2027-01-02"), days.first().date)
        assertEquals(4.3, days.first().tempMaxC, 0.0001)
        assertEquals(1.0, days.first().tempMinC, 0.0001)
        assertEquals(3.5, days.first().precipSumMm, 0.0001)
        assertEquals(LocalDate.parse("2027-01-31"), days.last().date)
    }

    @Test
    fun mapsGeocodingFixtureAndPutsRussiaFirst() {
        val response =
            json.decodeFromString(
                OpenMeteoGeocodingResponse.serializer(),
                resourceText("/fixtures/geocoding_spb.json"),
            )

        val results = response.toSearchResults()

        assertTrue(results.isNotEmpty())
        assertEquals("RU", results.first().countryCode)
        assertEquals("Санкт-Петербург", results.first().name)
        assertEquals("Europe/Moscow", results.first().timezone)
    }

    private fun resourceText(path: String): String =
        checkNotNull(javaClass.getResource(path)) { "Missing fixture $path" }.readText()
}
