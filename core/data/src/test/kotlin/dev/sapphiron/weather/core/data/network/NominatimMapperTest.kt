package dev.sapphiron.weather.core.data.network

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NominatimMapperTest {
    private val json = Json { ignoreUnknownKeys = true }

    private fun resourceText(path: String): String =
        requireNotNull(javaClass.getResourceAsStream(path)).bufferedReader().use { it.readText() }

    @Test
    fun mapsRealSaintPetersburgReverseResponse() {
        val dto =
            json.decodeFromString(
                NominatimReverseDto.serializer(),
                resourceText("/fixtures/nominatim_reverse_spb.json"),
            )

        val result = dto.toLocationSearchResult(59.9386, 30.3141, "Europe/Moscow")

        assertEquals("Санкт-Петербург", result?.name)
        assertEquals("Россия", result?.country)
        assertEquals("RU", result?.countryCode)
        assertEquals("Europe/Moscow", result?.timezone)
        assertEquals(59.9386, result?.latitude ?: 0.0, 0.0)
        assertEquals(30.3141, result?.longitude ?: 0.0, 0.0)
    }

    @Test
    fun errorResponseMapsToNull() {
        val dto =
            json.decodeFromString(
                NominatimReverseDto.serializer(),
                """{"error":"Unable to geocode"}""",
            )

        assertNull(dto.toLocationSearchResult(0.0, 0.0, "UTC"))
    }
}
