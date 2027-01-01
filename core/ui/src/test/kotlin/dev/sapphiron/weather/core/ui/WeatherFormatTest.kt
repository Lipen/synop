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
    }

    private fun Context.withLocale(locale: Locale): Context {
        val configuration = Configuration(resources.configuration)
        configuration.setLocale(locale)
        return createConfigurationContext(configuration)
    }
}
