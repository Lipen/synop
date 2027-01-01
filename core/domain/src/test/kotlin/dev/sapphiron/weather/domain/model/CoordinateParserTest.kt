package dev.sapphiron.weather.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoordinateParserTest {
    @Test
    fun ambiguousPairReturnsBothOrders() {
        val candidates = CoordinateParser.parse("30 60")

        assertEquals(
            listOf(
                CoordinateCandidate(latitude = 30.0, longitude = 60.0),
                CoordinateCandidate(latitude = 60.0, longitude = 30.0),
            ),
            candidates,
        )
    }

    @Test
    fun longitudeOutsideLatitudeRangeForcesOrder() {
        assertEquals(
            listOf(CoordinateCandidate(latitude = 59.94, longitude = 130.31)),
            CoordinateParser.parse("130.31, 59.94"),
        )
        assertEquals(
            listOf(CoordinateCandidate(latitude = 59.94, longitude = -130.31)),
            CoordinateParser.parse("59.94 -130.31"),
        )
    }

    @Test
    fun cityQueryAndInvalidCoordinatesAreNotCoordinates() {
        assertTrue(CoordinateParser.parse("Санкт-Петербург").isEmpty())
        assertTrue(CoordinateParser.parse("30").isEmpty())
        assertTrue(CoordinateParser.parse("30 60 90").isEmpty())
        assertTrue(CoordinateParser.parse("200 60").isEmpty())
        assertTrue(CoordinateParser.parse("30 abc").isEmpty())
    }

    @Test
    fun duplicatePairIsCollapsed() {
        assertEquals(
            listOf(CoordinateCandidate(latitude = 30.0, longitude = 30.0)),
            CoordinateParser.parse("30 30"),
        )
    }
}
