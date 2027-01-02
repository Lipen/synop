package dev.sapphiron.weather.core.ui

import android.content.Context
import android.content.res.Configuration
import dev.sapphiron.weather.domain.settings.TemperatureUnit
import dev.sapphiron.weather.domain.settings.WindUnit
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WeatherFormatTest {
    @Test
    fun formatsNumbersWithContextLocale() {
        val app = RuntimeEnvironment.getApplication()
        val russian = app.withLocale(Locale.forLanguageTag("ru"))
        val english = app.withLocale(Locale.forLanguageTag("en"))

        assertEquals("4,1\u00A0°C", WeatherFormat.temperature(russian, 4.1, TemperatureUnit.CELSIUS))
        assertEquals("4.1\u00A0°C", WeatherFormat.temperature(english, 4.1, TemperatureUnit.CELSIUS))
        assertEquals("6,0\u00A0м/с", WeatherFormat.wind(russian, 6.0, WindUnit.MS))
        assertEquals("6.0\u00A0m/s", WeatherFormat.wind(english, 6.0, WindUnit.MS))
    }

    @Test
    fun signedShortTemperatureShowsPlusForNonNegativeValues() {
        val app = RuntimeEnvironment.getApplication()
        val russian = app.withLocale(Locale.forLanguageTag("ru"))

        assertEquals("+3°", WeatherFormat.temperatureShort(russian, 3.2, TemperatureUnit.CELSIUS, signed = true))
        assertEquals("0°", WeatherFormat.temperatureShort(russian, -0.2, TemperatureUnit.CELSIUS, signed = true))
        assertEquals("-4°", WeatherFormat.temperatureShort(russian, -4.4, TemperatureUnit.CELSIUS, signed = true))
        assertEquals("3°", WeatherFormat.temperatureShort(russian, 3.2, TemperatureUnit.CELSIUS))
        assertEquals("0°", WeatherFormat.temperatureShort(russian, -0.4, TemperatureUnit.CELSIUS))
    }

    @Test
    fun updatedAtShowsRelativeAge() {
        val app = RuntimeEnvironment.getApplication()
        val english = app.withLocale(Locale.forLanguageTag("en"))
        val base = Instant.parse("2027-01-01T18:36:00Z")

        assertEquals(
            "Updated at\u00A018:36 (just now)",
            WeatherFormat.updatedAt(english, base, ZoneOffset.UTC, base),
        )
        assertEquals(
            "Updated at\u00A018:36 (3s ago)",
            WeatherFormat.updatedAt(english, base, ZoneOffset.UTC, base.plusSeconds(3)),
        )
        assertEquals(
            "Updated at\u00A018:36 (5m ago)",
            WeatherFormat.updatedAt(english, base, ZoneOffset.UTC, base.plusSeconds(300)),
        )
        assertEquals(
            "Updated at\u00A018:36 (2h ago)",
            WeatherFormat.updatedAt(english, base, ZoneOffset.UTC, base.plusSeconds(7_200)),
        )
        assertEquals(
            "Updated at\u00A018:36 (3d ago)",
            WeatherFormat.updatedAt(english, base, ZoneOffset.UTC, base.plusSeconds(3 * 86_400)),
        )
    }

    @Test
    fun signedTemperatureRangeAddsPlusForPositiveValues() {
        val app = RuntimeEnvironment.getApplication()
        val english = app.withLocale(Locale.forLanguageTag("en"))

        assertEquals("1…4\u00A0°C", WeatherFormat.temperatureRange(english, 1.2, 4.4, TemperatureUnit.CELSIUS))
        assertEquals(
            "+1…+4\u00A0°C",
            WeatherFormat.temperatureRange(english, 1.2, 4.4, TemperatureUnit.CELSIUS, signed = true),
        )
        assertEquals(
            "-3…0\u00A0°C",
            WeatherFormat.temperatureRange(english, -3.4, -0.2, TemperatureUnit.CELSIUS, signed = true),
        )
        assertEquals(
            "-3…+2\u00A0°C",
            WeatherFormat.temperatureRange(english, -2.6, 2.4, TemperatureUnit.CELSIUS, signed = true),
        )
    }

    @Test
    fun updatedAgoShowsShortRelativeAge() {
        val app = RuntimeEnvironment.getApplication()
        val russian = app.withLocale(Locale.forLanguageTag("ru"))
        val english = app.withLocale(Locale.forLanguageTag("en"))
        val base = Instant.parse("2027-01-01T18:36:00Z")

        assertEquals("только что", WeatherFormat.updatedAgo(russian, base, base))
        assertEquals("5 мин назад", WeatherFormat.updatedAgo(russian, base, base.plusSeconds(300)))
        assertEquals("2 ч назад", WeatherFormat.updatedAgo(russian, base, base.plusSeconds(7_200)))
        assertEquals("just now", WeatherFormat.updatedAgo(english, base, base))
        assertEquals("5m ago", WeatherFormat.updatedAgo(english, base, base.plusSeconds(300)))
        assertEquals("2h ago", WeatherFormat.updatedAgo(english, base, base.plusSeconds(7_200)))
    }

    @Test
    fun dayLabelNamesYesterdayTodayAndTomorrow() {
        val app = RuntimeEnvironment.getApplication()
        val russian = app.withLocale(Locale.forLanguageTag("ru"))
        val english = app.withLocale(Locale.forLanguageTag("en"))
        val today = LocalDate.of(2027, 1, 2)

        assertEquals("Вчера", WeatherFormat.dayLabel(russian, today.minusDays(1), today, ZoneOffset.UTC))
        assertEquals("Сегодня", WeatherFormat.dayLabel(russian, today, today, ZoneOffset.UTC))
        assertEquals("Завтра", WeatherFormat.dayLabel(russian, today.plusDays(1), today, ZoneOffset.UTC))
        assertEquals("Yesterday", WeatherFormat.dayLabel(english, today.minusDays(1), today, ZoneOffset.UTC))
    }

    private fun Context.withLocale(locale: Locale): Context {
        val configuration = Configuration(resources.configuration)
        configuration.setLocale(locale)
        return createConfigurationContext(configuration)
    }
}
