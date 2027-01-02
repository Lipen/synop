package dev.sapphiron.weather.feature.surfaces.widget

import dev.sapphiron.weather.domain.model.CurrentWeather
import dev.sapphiron.weather.domain.model.DailyForecast
import dev.sapphiron.weather.domain.model.WeatherCondition
import dev.sapphiron.weather.domain.model.WeatherSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class WidgetFormatTest {
    @Test
    fun selectsFormatByWidgetSize() {
        assertEquals(WidgetFormat.ROW, widgetFormat(350f, 70f))
        assertEquals(WidgetFormat.ROW, widgetFormat(150f, 70f))
        assertEquals(WidgetFormat.COMPACT, widgetFormat(150f, 150f))
        assertEquals(WidgetFormat.COMPACT, widgetFormat(180f, 230f))
        assertEquals(WidgetFormat.WIDE, widgetFormat(350f, 150f))
        assertEquals(WidgetFormat.WIDE, widgetFormat(250f, 230f))
    }

    @Test
    fun upcomingDaysSkipPastDaysAndKeepThree() {
        val base = Instant.parse("2027-01-02T10:45:00Z")
        val snapshot = snapshot(base)

        val days = upcomingDays(snapshot, LocalDate.of(2027, 1, 2), 3)

        assertEquals(3, days.size)
        assertEquals(LocalDate.of(2027, 1, 2), days.first().date)
        assertEquals(LocalDate.of(2027, 1, 4), days.last().date)
    }

    private fun snapshot(base: Instant): WeatherSnapshot =
        WeatherSnapshot(
            locationId = "test",
            fetchedAt = base,
            headlineModel = "best_match",
            current =
                CurrentWeather(
                    time = base,
                    temperatureC = 3.0,
                    feelsLikeC = 1.0,
                    condition = WeatherCondition.OVERCAST,
                    isDay = true,
                    humidityPercent = 80,
                    dewPointC = 0.0,
                    pressureHpa = 1010.0,
                    windMs = 4.0,
                    windDirDeg = 180,
                    windGustMs = 6.0,
                    cloudCoverPercent = 100,
                    precipitationMm = 0.0,
                ),
            hourly = emptyList(),
            daily =
                listOf(-1, 0, 1, 2, 3).map { offset ->
                    val date = LocalDate.of(2027, 1, 2).plusDays(offset.toLong())
                    DailyForecast(
                        date = date,
                        condition = WeatherCondition.OVERCAST,
                        tempMinC = -2.0,
                        tempMaxC = 2.0,
                        precipSumMm = 0.4,
                        precipProbabilityMax = 40,
                        windMaxMs = 5.0,
                        windGustMaxMs = 8.0,
                        windDirDeg = 180,
                    )
                },
        )
}
