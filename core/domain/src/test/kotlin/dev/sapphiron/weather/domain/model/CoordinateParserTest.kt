package dev.sapphiron.weather.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CoordinateParserTest {
    @Test
    fun parsesLongitudeThenLatitude() {
        assertEquals(
            CoordinateCandidate(latitude = 60.0, longitude = 30.0),
            CoordinateParser.parse("30 60"),
        )
        assertEquals(
            CoordinateCandidate(latitude = 59.94, longitude = 30.31),
            CoordinateParser.parse("30.31, 59.94"),
        )
    }

    @Test
    fun coordinateRangesAreValidatedInFixedOrder() {
        assertEquals(
            CoordinateCandidate(latitude = 59.94, longitude = 130.31),
            CoordinateParser.parse("130.31; 59.94"),
        )
        assertNull(CoordinateParser.parse("200 60"))
        assertNull(CoordinateParser.parse("30 91"))
        assertNull(CoordinateParser.parse("30 -91"))
    }

    @Test
    fun cityQueryAndInvalidInputAreNotCoordinates() {
        assertNull(CoordinateParser.parse("Санкт-Петербург"))
        assertNull(CoordinateParser.parse("30"))
        assertNull(CoordinateParser.parse("30 60 90"))
        assertNull(CoordinateParser.parse("30 abc"))
    }
}
