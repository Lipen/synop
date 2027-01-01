package dev.sapphiron.weather.core.data.settings

import dev.sapphiron.weather.domain.settings.PrecipUnit
import dev.sapphiron.weather.domain.settings.PressureUnit
import dev.sapphiron.weather.domain.settings.TemperatureUnit
import dev.sapphiron.weather.domain.settings.ThemeMode
import dev.sapphiron.weather.domain.settings.WindUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsRepositoryTest {
    @Test
    fun updatesSettingsAndReadsThemBack() =
        runBlocking {
            val context = RuntimeEnvironment.getApplication()
            val repository = SettingsRepositoryImpl(context.settingsDataStore)

            repository.update {
                it.copy(
                    temperatureUnit = TemperatureUnit.FAHRENHEIT,
                    windUnit = WindUnit.KMH,
                    pressureUnit = PressureUnit.HPA,
                    precipUnit = PrecipUnit.INCH,
                    themeMode = ThemeMode.DARK,
                    refreshIntervalMinutes = 60,
                    notificationsEnabled = true,
                )
            }

            val settings = repository.settings.first()
            assertEquals(TemperatureUnit.FAHRENHEIT, settings.temperatureUnit)
            assertEquals(WindUnit.KMH, settings.windUnit)
            assertEquals(PressureUnit.HPA, settings.pressureUnit)
            assertEquals(PrecipUnit.INCH, settings.precipUnit)
            assertEquals(ThemeMode.DARK, settings.themeMode)
            assertEquals(60, settings.refreshIntervalMinutes)
            assertEquals(true, settings.notificationsEnabled)
        }

    @Test
    fun clampsLegacyShortRefreshIntervalToThirtyMinutes() =
        runBlocking {
            val context = RuntimeEnvironment.getApplication()
            val repository = SettingsRepositoryImpl(context.settingsDataStore)

            repository.update { it.copy(refreshIntervalMinutes = 15) }

            assertEquals(30, repository.settings.first().refreshIntervalMinutes)
        }
}
