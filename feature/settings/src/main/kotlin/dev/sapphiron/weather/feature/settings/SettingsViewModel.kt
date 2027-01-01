package dev.sapphiron.weather.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.sapphiron.weather.core.ui.AppLanguage
import dev.sapphiron.weather.core.ui.AppLocale
import dev.sapphiron.weather.domain.settings.PrecipUnit
import dev.sapphiron.weather.domain.settings.PressureUnit
import dev.sapphiron.weather.domain.settings.Settings
import dev.sapphiron.weather.domain.settings.SettingsRepository
import dev.sapphiron.weather.domain.settings.TemperatureUnit
import dev.sapphiron.weather.domain.settings.ThemeMode
import dev.sapphiron.weather.domain.settings.WindUnit
import dev.sapphiron.weather.domain.surfaces.SurfaceUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val surfaceUpdater: SurfaceUpdater,
) : ViewModel() {
    private val _language = MutableStateFlow(AppLocale.currentOption())
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    val settings: StateFlow<Settings> =
        settingsRepository.settings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = Settings(),
        )

    fun setLanguage(language: AppLanguage) {
        if (_language.value == language) {
            return
        }
        _language.value = language
        AppLocale.apply(language)
        viewModelScope.launch { surfaceUpdater.updateAll() }
    }

    fun setTemperatureUnit(unit: TemperatureUnit) {
        update { it.copy(temperatureUnit = unit) }
    }

    fun setWindUnit(unit: WindUnit) {
        update { it.copy(windUnit = unit) }
    }

    fun setPressureUnit(unit: PressureUnit) {
        update { it.copy(pressureUnit = unit) }
    }

    fun setPrecipUnit(unit: PrecipUnit) {
        update { it.copy(precipUnit = unit) }
    }

    fun setThemeMode(mode: ThemeMode) {
        update { it.copy(themeMode = mode) }
    }

    fun setRefreshInterval(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(refreshIntervalMinutes = minutes) }
            surfaceUpdater.rescheduleRefresh(minutes)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(notificationsEnabled = enabled) }
            surfaceUpdater.updateAll()
        }
    }

    private fun update(transform: (Settings) -> Settings) {
        viewModelScope.launch {
            settingsRepository.update(transform)
            surfaceUpdater.updateAll()
        }
    }
}

val settingsModule =
    module {
        viewModel { SettingsViewModel(get(), get()) }
    }
