package dev.sapphiron.weather.feature.weather

import dev.sapphiron.weather.domain.model.HourlyPoint
import dev.sapphiron.weather.domain.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import kotlin.math.abs

class DetailInsightsTest {
    private fun hour(
        time: Instant,
        pressureHpa: Double = 1013.0,
        precipMm: Double = 0.0,
        uv: Double? = null,
    ) = HourlyPoint(
        time = time,
        temperatureC = 1.0,
        feelsLikeC = -1.0,
        condition = WeatherCondition.CLEAR,
        isDay = true,
        humidityPercent = 70,
        dewPointC = 4.0,
        pressureHpa = pressureHpa,
        precipProbabilityPercent = 20,
        precipMm = precipMm,
        windMs = 3.0,
        windDirDeg = 180,
        windGustMs = 5.0,
        cloudCoverPercent = 30,
        uvIndex = uv,
    )

    @Test
    fun comfortZoneFollowsDewPointThresholds() {
        assertEquals(ComfortZone.DRY, comfortZone(9.9))
        assertEquals(ComfortZone.COMFORTABLE, comfortZone(10.0))
        assertEquals(ComfortZone.COMFORTABLE, comfortZone(15.9))
        assertEquals(ComfortZone.HUMID, comfortZone(16.0))
        assertEquals(ComfortZone.STUFFY, comfortZone(21.0))
    }

    @Test
    fun pressureTrendLooksThreeHoursBack() {
        val now = Instant.parse("2027-01-02T12:00:00Z")
        val hours = listOf(hour(now.minus(Duration.ofHours(3)), pressureHpa = 1010.0), hour(now, pressureHpa = 1013.0))
        assertEquals(PressureTrend.RISING, pressureTrend(hours, 1012.5, now))
        assertEquals(PressureTrend.FALLING, pressureTrend(hours, 1008.5, now))
        assertEquals(PressureTrend.STEADY, pressureTrend(hours, 1010.5, now))
    }

    @Test
    fun nearestPrecipitationPicksCurrentBucket() {
        val now = Instant.parse("2027-01-02T12:45:00Z")
        val hours =
            listOf(
                hour(Instant.parse("2027-01-02T12:00:00Z"), precipMm = 0.2),
                hour(Instant.parse("2027-01-02T14:00:00Z"), precipMm = 1.0),
            )
        assertEquals(Instant.parse("2027-01-02T12:00:00Z"), nearestPrecipitationHour(hours, now)?.time)
        assertNull(nearestPrecipitationHour(emptyList(), now))
    }

    @Test
    fun hourIndexMapsFractionToBucket() {
        assertEquals(0, hourIndexAtFraction(0f, 12))
        assertEquals(6, hourIndexAtFraction(0.5f, 12))
        assertEquals(11, hourIndexAtFraction(1f, 12))
        assertEquals(0, hourIndexAtFraction(0.5f, 0))
    }

    @Test
    fun sunCountdownReportsPhaseAndProgress() {
        val sunrise = Instant.parse("2027-01-02T08:00:00Z")
        val sunset = Instant.parse("2027-01-02T18:00:00Z")
        val nextSunrise = Instant.parse("2027-01-03T08:00:00Z")
        val before = sunCountdown(sunrise, sunset, nextSunrise, Instant.parse("2027-01-02T07:00:00Z"))
        assertEquals(SunPhase.BEFORE_SUNRISE, before.phase)
        assertEquals(Duration.ofHours(1), before.remaining)
        val day = sunCountdown(sunrise, sunset, nextSunrise, Instant.parse("2027-01-02T13:00:00Z"))
        assertEquals(SunPhase.DAY, day.phase)
        assertEquals(0.5f, day.progress)
        assertEquals(Duration.ofHours(5), day.remaining)
        val night = sunCountdown(sunrise, sunset, nextSunrise, Instant.parse("2027-01-02T20:00:00Z"))
        assertEquals(SunPhase.AFTER_SUNSET, night.phase)
        assertEquals(Duration.ofHours(12), night.remaining)
        assertEquals(sunset, sunTimeAtFraction(sunrise, sunset, 1f))
    }

    @Test
    fun uvProtectionRangeCoversHoursAtOrAboveThree() {
        val dayStart = Instant.parse("2027-01-02T00:00:00Z")
        val dayEnd = Instant.parse("2027-01-03T00:00:00Z")
        val hours =
            listOf(
                hour(Instant.parse("2027-01-02T09:00:00Z"), uv = 1.0),
                hour(Instant.parse("2027-01-02T11:00:00Z"), uv = 3.2),
                hour(Instant.parse("2027-01-02T15:00:00Z"), uv = 4.0),
                hour(Instant.parse("2027-01-02T17:00:00Z"), uv = 2.0),
            )
        val range = uvProtectionRange(hours, dayStart, dayEnd)
        assertNotNull(range)
        assertEquals(Instant.parse("2027-01-02T11:00:00Z"), range?.first)
        assertEquals(Instant.parse("2027-01-02T15:00:00Z"), range?.second)
        assertNull(uvProtectionRange(hours.map { it.copy(uvIndex = 1.0) }, dayStart, dayEnd))
    }

    @Test
    fun cloudClustersGrowWithCoverAndStayInFrame() {
        assertTrue(cloudClusters(0f, 1).isEmpty())
        val light = cloudClusters(0.3f, 1)
        val heavy = cloudClusters(0.95f, 1)
        assertTrue(light.isNotEmpty())
        assertTrue(heavy.size > light.size)
        assertTrue(heavy.all { it.tone in 0f..1f && it.x in 0f..1f && it.scale > 0f })
        assertTrue(cloudNoise(1, 2) in 0f..1f)
    }

    @Test
    fun windFlowDegreesOpposesMeteorologicalDirection() {
        assertEquals(0f, windFlowDegrees(180))
        assertEquals(180f, windFlowDegrees(0))
        assertEquals(3f, windFlowDegrees(183))
        assertEquals(270f, windFlowDegrees(90))
    }

    @Test
    fun cloudLayoutKeepsShapeAcrossHours() {
        val first = cloudClusters(0.5f, 12)
        val next = cloudClusters(0.5f, 13)
        assertEquals(first.size, next.size)
        first.zip(next).forEach { (a, b) ->
            assertEquals(a.y, b.y, 0.0001f)
            assertEquals(a.scale, b.scale, 0.0001f)
            assertEquals(a.tone, b.tone, 0.0001f)
            assertEquals(a.seed, b.seed)
            assertTrue(abs(a.x - b.x) < 0.01f)
        }
    }

    @Test
    fun fractionsClampToScale() {
        assertEquals(0f, uvFraction(-1.0))
        assertEquals(1f, uvFraction(20.0))
        assertEquals(0f, pressureFraction(900.0))
        assertEquals(1f, pressureFraction(1100.0))
        assertTrue(hourIndexAtFraction(0.99f, 12) == 11)
    }
}
