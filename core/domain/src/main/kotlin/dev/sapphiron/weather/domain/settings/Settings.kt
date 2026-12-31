package dev.sapphiron.weather.domain.settings

import kotlinx.coroutines.flow.Flow

enum class TemperatureUnit { CELSIUS, FAHRENHEIT }

enum class WindUnit { MS, KMH, MPH }

enum class PressureUnit { HPA, MMHG }

enum class PrecipUnit { MM, INCH }

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class Settings(
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val windUnit: WindUnit = WindUnit.MS,
    val pressureUnit: PressureUnit = PressureUnit.MMHG,
    val precipUnit: PrecipUnit = PrecipUnit.MM,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val refreshIntervalMinutes: Int = 30,
    val notificationsEnabled: Boolean = false,
)

interface SettingsRepository {
    val settings: Flow<Settings>

    suspend fun update(transform: (Settings) -> Settings)
}
