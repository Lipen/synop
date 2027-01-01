package dev.sapphiron.weather.core.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.sapphiron.weather.domain.settings.PrecipUnit
import dev.sapphiron.weather.domain.settings.PressureUnit
import dev.sapphiron.weather.domain.settings.Settings
import dev.sapphiron.weather.domain.settings.SettingsRepository
import dev.sapphiron.weather.domain.settings.TemperatureUnit
import dev.sapphiron.weather.domain.settings.ThemeMode
import dev.sapphiron.weather.domain.settings.WindUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {
    override val settings: Flow<Settings> = dataStore.data.map { it.toSettings() }

    override suspend fun update(transform: (Settings) -> Settings) {
        dataStore.edit { preferences ->
            val updated = transform(preferences.toSettings())
            preferences[Keys.TEMPERATURE_UNIT] = updated.temperatureUnit.name
            preferences[Keys.WIND_UNIT] = updated.windUnit.name
            preferences[Keys.PRESSURE_UNIT] = updated.pressureUnit.name
            preferences[Keys.PRECIP_UNIT] = updated.precipUnit.name
            preferences[Keys.THEME_MODE] = updated.themeMode.name
            preferences[Keys.REFRESH_INTERVAL] =
                updated.refreshIntervalMinutes.coerceIn(MIN_REFRESH_INTERVAL, MAX_REFRESH_INTERVAL)
            preferences[Keys.NOTIFICATIONS_ENABLED] = updated.notificationsEnabled
        }
    }

    private fun Preferences.toSettings(): Settings =
        Settings(
            temperatureUnit = enumOr(this[Keys.TEMPERATURE_UNIT], TemperatureUnit.CELSIUS),
            windUnit = enumOr(this[Keys.WIND_UNIT], WindUnit.MS),
            pressureUnit = enumOr(this[Keys.PRESSURE_UNIT], PressureUnit.MMHG),
            precipUnit = enumOr(this[Keys.PRECIP_UNIT], PrecipUnit.MM),
            themeMode = enumOr(this[Keys.THEME_MODE], ThemeMode.SYSTEM),
            refreshIntervalMinutes =
                (this[Keys.REFRESH_INTERVAL] ?: DEFAULT_REFRESH_INTERVAL)
                    .coerceIn(MIN_REFRESH_INTERVAL, MAX_REFRESH_INTERVAL),
            notificationsEnabled = this[Keys.NOTIFICATIONS_ENABLED] ?: false,
        )

    private inline fun <reified T : Enum<T>> enumOr(
        value: String?,
        default: T,
    ): T = value?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: default

    private companion object {
        const val DEFAULT_REFRESH_INTERVAL = 30
        const val MIN_REFRESH_INTERVAL = 30
        const val MAX_REFRESH_INTERVAL = 180
    }

    private object Keys {
        val TEMPERATURE_UNIT = stringPreferencesKey("temperature_unit")
        val WIND_UNIT = stringPreferencesKey("wind_unit")
        val PRESSURE_UNIT = stringPreferencesKey("pressure_unit")
        val PRECIP_UNIT = stringPreferencesKey("precip_unit")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REFRESH_INTERVAL = intPreferencesKey("refresh_interval_minutes")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }
}
