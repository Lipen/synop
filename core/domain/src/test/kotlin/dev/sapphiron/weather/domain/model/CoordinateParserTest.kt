package dev.sapphiron.weather.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class CoordinateParserTest {
    @Test
    fun unlabelledPairIsLatitudeThenLongitude() {
        assertParsed("60 30", latitude = 60.0, longitude = 30.0)
        assertParsed("60, 30", latitude = 60.0, longitude = 30.0)
        assertParsed("60,30", latitude = 60.0, longitude = 30.0)
        assertParsed("-33.87 151.21", latitude = -33.87, longitude = 151.21)
        assertParsed("-33,87 -151,21", latitude = -33.87, longitude = -151.21)
        assertParsed("+60 +30", latitude = 60.0, longitude = 30.0)
    }

    @Test
    fun hemisphereLabelsDetermineAxisAndOrder() {
        assertParsed("59.94N 30.31E", latitude = 59.94, longitude = 30.31)
        assertParsed("N59.94 E30.31", latitude = 59.94, longitude = 30.31)
        assertParsed("N 59.94, E 30.31", latitude = 59.94, longitude = 30.31)
        assertParsed("30.31E 59.94N", latitude = 59.94, longitude = 30.31)
        assertParsed("33.8688S 151.2093E", latitude = -33.8688, longitude = 151.2093)
        assertParsed("59.94N 30.31", latitude = 59.94, longitude = 30.31)
        assertParsed("30.31E 59.94", latitude = 59.94, longitude = 30.31)
        assertParsed("-33.8688S 151.2093E", latitude = -33.8688, longitude = 151.2093)
    }

    @Test
    fun supportsCyrillicDirectionsAndAbbreviations() {
        assertParsed("59.94С 30.31В", latitude = 59.94, longitude = 30.31)
        assertParsed("59.94 с.ш. 30.31 в.д.", latitude = 59.94, longitude = 30.31)
        assertParsed("33.8688 ю.ш. 151.2093 в.д.", latitude = -33.8688, longitude = 151.2093)
        assertParsed("40.7128 с.ш. 74.0060 з.д.", latitude = 40.7128, longitude = -74.006)
    }

    @Test
    fun supportsDegreesMinutesSecondsAndDecimalDegrees() {
        assertParsed("59°56′19″N 30°18′50″E", latitude = 59.938611, longitude = 30.313889, delta = 1e-5)
        assertParsed("59°56'19\"N 30°18'50\"E", latitude = 59.938611, longitude = 30.313889, delta = 1e-5)
        assertParsed("59° 56.5′ N 30° 18.5′ E", latitude = 59.941667, longitude = 30.308333, delta = 1e-5)
        assertParsed("59.94°N 30.31°E", latitude = 59.94, longitude = 30.31)
        assertParsed("30° 59°", latitude = 30.0, longitude = 59.0)
    }

    @Test
    fun plainSingleNumbersFallThroughToNameSearch() {
        assertEquals(CoordinateParseResult.NotCoordinates, CoordinateParser.parse("197755"))
        assertEquals(CoordinateParseResult.NotCoordinates, CoordinateParser.parse("10117"))
        assertEquals(CoordinateParseResult.NotCoordinates, CoordinateParser.parse("30"))
        assertEquals(CoordinateParseResult.NotCoordinates, CoordinateParser.parse("59.94"))
        assertEquals(CoordinateParseResult.NotCoordinates, CoordinateParser.parse("-33.87"))
        assertEquals(CoordinateParseResult.NotCoordinates, CoordinateParser.parse(""))
        assertEquals(CoordinateParseResult.NotCoordinates, CoordinateParser.parse("   "))
    }

    @Test
    fun reportsIncompleteMarkedInput() {
        assertInvalid("30°", CoordinateError.INCOMPLETE)
        assertInvalid("59.94N", CoordinateError.INCOMPLETE)
        assertInvalid("N 59", CoordinateError.INCOMPLETE)
        assertInvalid("N59", CoordinateError.INCOMPLETE)
    }

    @Test
    fun reportsRangeErrors() {
        assertInvalid("91 30", CoordinateError.LATITUDE_OUT_OF_RANGE)
        assertInvalid("-91 30", CoordinateError.LATITUDE_OUT_OF_RANGE)
        assertInvalid("N 91 E 30", CoordinateError.LATITUDE_OUT_OF_RANGE)
        assertInvalid("60 181", CoordinateError.LONGITUDE_OUT_OF_RANGE)
        assertInvalid("60 -181", CoordinateError.LONGITUDE_OUT_OF_RANGE)
        assertInvalid("N 60 E 181", CoordinateError.LONGITUDE_OUT_OF_RANGE)
        assertInvalid("200 30", CoordinateError.LATITUDE_OUT_OF_RANGE)
    }

    @Test
    fun reportsAxisAndHemisphereConflicts() {
        assertInvalid("N 59 N 30", CoordinateError.SAME_AXIS)
        assertInvalid("60E 30E", CoordinateError.SAME_AXIS)
        assertInvalid("-59N 30E", CoordinateError.CONTRADICTING_HEMISPHERE)
        assertInvalid("+33S 151E", CoordinateError.CONTRADICTING_HEMISPHERE)
    }

    @Test
    fun reportsMalformedCoordinatesAndIgnoresCityNames() {
        assertInvalid("30X", CoordinateError.INVALID_FORMAT)
        assertInvalid("30 60 90", CoordinateError.INVALID_FORMAT)
        assertInvalid("59°60′00″N 30°E", CoordinateError.INVALID_FORMAT)
        assertEquals(CoordinateParseResult.NotCoordinates, CoordinateParser.parse("Санкт-Петербург"))
        assertEquals(CoordinateParseResult.NotCoordinates, CoordinateParser.parse("30 abc"))
        assertEquals(CoordinateParseResult.NotCoordinates, CoordinateParser.parse("New York 2"))
    }

    private fun assertParsed(
        input: String,
        latitude: Double,
        longitude: Double,
        delta: Double = 0.0,
    ) {
        val result = CoordinateParser.parse(input)
        assertEquals("Expected valid coordinates for '$input'", CoordinateParseResult.Parsed::class, result::class)
        val parsed = result as CoordinateParseResult.Parsed
        assertEquals("latitude for '$input'", latitude, parsed.latitude, delta)
        assertEquals("longitude for '$input'", longitude, parsed.longitude, delta)
    }

    private fun assertInvalid(
        input: String,
        error: CoordinateError,
    ) {
        assertEquals(
            "Expected $error for '$input'",
            CoordinateParseResult.Invalid(error),
            CoordinateParser.parse(input),
        )
    }
}
