package dev.sapphiron.weather.feature.weather

import dev.sapphiron.weather.domain.model.DailyForecast
import dev.sapphiron.weather.domain.model.HourlyPoint
import dev.sapphiron.weather.domain.model.WeatherCondition
import dev.sapphiron.weather.domain.settings.TemperatureUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class DaysLogicTest {
    private val base = Instant.parse("2027-01-01T00:00:00Z")
    private val zone = ZoneOffset.UTC

    @Test
    fun todayChartExtendsToAtLeastTwelveHoursAhead() {
        assertEquals(34f, dayChartEndHour(22f), 0.0001f)
        assertEquals(24f, dayChartEndHour(6f), 0.0001f)
        assertEquals(36f, dayChartEndHour(23.5f), 0.0001f)
        assertEquals(35f, dayChartEndHour(22.6f), 0.0001f)
    }

    @Test
    fun nearestHourIndexFollowsTimeAfterDataWindowShift() {
        val hours = (0 until 4).map { hour -> hourAt(hour) }
        assertEquals(0, nearestHourIndex(hours, base.toEpochMilli()))
        assertEquals(2, nearestHourIndex(hours, base.plusSeconds(2 * 3600L).toEpochMilli()))
        assertNull(nearestHourIndex(hours, null))
        assertNull(nearestHourIndex(emptyList(), base.toEpochMilli()))
    }

    @Test
    fun nearestHourIndexUsesClosestHourWhenExactTimeIsMissing() {
        val hours = listOf(hourAt(0), hourAt(2), hourAt(4))
        val atOne = base.plusSeconds(3600L).toEpochMilli()
        assertEquals(0, nearestHourIndex(hours, atOne))
        val atThree = base.plusSeconds(3 * 3600L).toEpochMilli()
        assertEquals(1, nearestHourIndex(hours, atThree))
    }

    @Test
    fun nicePrecipitationAxisStaysPositiveAndCoversMaximum() {
        assertEquals(1f, nicePrecipitationAxisMax(0f), 0.0001f)
        assertEquals(0.2f, nicePrecipitationAxisMax(0.126f), 0.0001f)
        assertEquals(4f, nicePrecipitationAxisMax(3.2f), 0.0001f)
        assertEquals(20f, nicePrecipitationAxisMax(12f), 0.0001f)
        listOf(0.01f, 0.5f, 1f, 7.9f, 99f).forEach { max ->
            assertTrue(nicePrecipitationAxisMax(max) >= max)
        }
    }

    @Test
    fun temperatureAxisUsesWholeDegreesAndCoversData() {
        val axis = niceTemperatureAxis(3.2f, 3.9f, TemperatureUnit.CELSIUS)
        assertEquals(3f, axis.minC, 0.0001f)
        assertEquals(5f, axis.maxC, 0.0001f)
        val flat = niceTemperatureAxis(7f, 7f, TemperatureUnit.CELSIUS)
        assertEquals(6f, flat.minC, 0.0001f)
        assertEquals(8f, flat.maxC, 0.0001f)
        val fahrenheit = niceTemperatureAxis(0f, 10f, TemperatureUnit.FAHRENHEIT)
        assertTrue(fahrenheit.minC <= 0f)
        assertTrue(fahrenheit.maxC >= 10f)
    }

    @Test
    fun linearAxisRoundsCenterAndCoversExtremes() {
        val axis = niceLinearAxis(748f, 749f)
        assertEquals(748f, axis.min, 0.0001f)
        assertEquals(750f, axis.max, 0.0001f)
        val wide = niceLinearAxis(1000f, 1004f)
        assertEquals(1000f, wide.min, 0.0001f)
        assertEquals(1004f, wide.max, 0.0001f)
        val flat = niceLinearAxis(10f, 10f)
        assertTrue(flat.min < 10f)
        assertTrue(flat.max > 10f)
    }

    @Test
    fun dayDetailAggregatesHourlyValues() {
        val day = day(date = LocalDate.parse("2027-01-01"))
        val detail =
            buildDayDetail(
                day = day,
                hours =
                    listOf(
                        hourAt(0, temp = 1.0, pressure = 740.0, humidity = 80, cloud = 60),
                        hourAt(1, temp = 2.0, pressure = 750.0, humidity = 90, cloud = 100),
                        hourAt(2, temp = 4.0, pressure = 760.0, humidity = 100, cloud = 80),
                    ),
            )
        assertEquals(LocalDate.parse("2027-01-01"), detail.date)
        assertEquals(7.0 / 3.0, detail.avgTemperatureC!!, 0.0001)
        assertEquals(750.0, detail.avgPressureHpa!!, 0.0001)
        assertEquals(740.0, detail.minPressureHpa!!, 0.0001)
        assertEquals(760.0, detail.maxPressureHpa!!, 0.0001)
        assertEquals(90, detail.avgHumidity)
        assertEquals(80, detail.minHumidity)
        assertEquals(100, detail.maxHumidity)
        assertEquals(80, detail.avgCloudCover)
        assertEquals(60, detail.minCloudCover)
        assertEquals(100, detail.maxCloudCover)
    }

    @Test
    fun dayDetailWithNoHoursHasNoDerivedValues() {
        val detail = buildDayDetail(day = day(LocalDate.parse("2027-01-02")), hours = emptyList())
        assertNull(detail.avgTemperatureC)
        assertNull(detail.avgPressureHpa)
        assertNull(detail.avgHumidity)
        assertNull(detail.avgCloudCover)
    }

    @Test
    fun dayPlanFindsLongestConsecutiveDryWindow() {
        val hours =
            listOf(
                hourAt(0, probability = 40, precip = 0.0),
                hourAt(1, probability = 10, precip = 0.0),
                hourAt(2, probability = 20, precip = 0.0),
                hourAt(3, probability = 80, precip = 1.0),
                hourAt(4, probability = 5, precip = 0.0),
                hourAt(5, probability = 30, precip = 0.05),
                hourAt(6, probability = 25, precip = 0.0),
                hourAt(7, probability = 90, precip = 2.0),
            )
        val plan = buildDayPlan(hours, zone)!!
        assertEquals(4, plan.dryWindow!!.startHour)
        assertEquals(7, plan.dryWindow!!.endHour)
        assertEquals(30, plan.dryWindow!!.maxProbabilityPercent)
    }

    @Test
    fun dayPlanRejectsIsolatedDryHourAndReportsWarmestHour() {
        val hours =
            listOf(
                hourAt(9, temp = 2.0, feels = 0.0, probability = 60, precip = 0.5),
                hourAt(10, temp = 4.0, feels = 2.0, probability = 80, precip = 0.8),
                hourAt(11, temp = 3.0, feels = 1.0, probability = 70, precip = 0.6),
            )
        val plan = buildDayPlan(hours, zone)!!
        assertNull(plan.dryWindow)
        assertEquals(10, plan.warmestHour)
        assertEquals(4.0, plan.warmestTemperatureC, 0.0001)
        assertEquals(2.0, plan.warmestFeelsLikeC, 0.0001)
    }

    @Test
    fun dayPlanRecognizesFullDryDay() {
        val hours = (0 until 24).map { hour -> hourAt(hour, probability = 0, precip = 0.0) }
        val plan = buildDayPlan(hours, zone)!!
        assertEquals(0, plan.dryWindow!!.startHour)
        assertEquals(24, plan.dryWindow!!.endHour)
        assertEquals(0, plan.dryWindow!!.maxProbabilityPercent)
    }

    private fun hourAt(
        hour: Int,
        temp: Double = 0.0,
        feels: Double = temp,
        pressure: Double = 750.0,
        humidity: Int = 80,
        cloud: Int = 50,
        probability: Int? = 0,
        precip: Double = 0.0,
    ): HourlyPoint =
        HourlyPoint(
            time = base.plusSeconds(hour * 3600L),
            temperatureC = temp,
            feelsLikeC = feels,
            condition = WeatherCondition.CLEAR,
            isDay = hour in 8..18,
            humidityPercent = humidity,
            dewPointC = 0.0,
            pressureHpa = pressure,
            precipProbabilityPercent = probability,
            precipMm = precip,
            windMs = 1.0,
            windDirDeg = 0,
            windGustMs = 2.0,
            cloudCoverPercent = cloud,
        )

    private fun day(date: LocalDate): DailyForecast =
        DailyForecast(
            date = date,
            condition = WeatherCondition.PARTLY_CLOUDY,
            tempMinC = 0.0,
            tempMaxC = 5.0,
            precipSumMm = 1.0,
            precipProbabilityMax = 50,
            windMaxMs = 3.0,
            windGustMaxMs = 5.0,
            windDirDeg = 180,
        )
}
