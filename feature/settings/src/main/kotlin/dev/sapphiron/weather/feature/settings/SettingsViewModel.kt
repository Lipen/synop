package dev.sapphiron.weather.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.sapphiron.weather.core.ui.AppLanguage
import dev.sapphiron.weather.core.ui.AppLocale
import dev.sapphiron.weather.domain.provider.WeatherProviderException
import dev.sapphiron.weather.domain.repository.DataError
import dev.sapphiron.weather.domain.settings.PrecipUnit
import dev.sapphiron.weather.domain.settings.PressureUnit
import dev.sapphiron.weather.domain.settings.Settings
import dev.sapphiron.weather.domain.settings.SettingsRepository
import dev.sapphiron.weather.domain.settings.TemperatureUnit
import dev.sapphiron.weather.domain.settings.ThemeMode
import dev.sapphiron.weather.domain.settings.WindUnit
import dev.sapphiron.weather.domain.surfaces.SurfaceUpdater
import dev.sapphiron.weather.domain.update.AppUpdate
import dev.sapphiron.weather.domain.update.UpdateRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module
import java.io.File

sealed interface UpdateUiState {
    data object Idle : UpdateUiState

    data object Checking : UpdateUiState

    data object UpToDate : UpdateUiState

    data class Available(
        val update: AppUpdate,
    ) : UpdateUiState

    data class Downloading(
        val update: AppUpdate,
        val progress: Float,
    ) : UpdateUiState

    data class Ready(
        val update: AppUpdate,
        val apk: File,
    ) : UpdateUiState

    data class Failed(
        val error: DataError,
    ) : UpdateUiState
}

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val surfaceUpdater: SurfaceUpdater,
    private val updateRepository: UpdateRepository,
) : ViewModel() {
    private val _language = MutableStateFlow(AppLocale.currentOption())
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    val settings: StateFlow<Settings> =
        settingsRepository.settings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = Settings(),
        )

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    fun checkForUpdates(
        currentVersion: String,
        force: Boolean = true,
    ) {
        val state = _updateState.value
        if (state is UpdateUiState.Checking || state is UpdateUiState.Downloading) {
            return
        }
        if (!force && state is UpdateUiState.Ready) {
            return
        }
        _updateState.value = UpdateUiState.Checking
        viewModelScope.launch {
            updateRepository
                .checkForUpdate(currentVersion, force)
                .onSuccess { update ->
                    _updateState.value =
                        if (update == null) UpdateUiState.UpToDate else UpdateUiState.Available(update)
                }.onFailure { error ->
                    _updateState.value = UpdateUiState.Failed(error.toDataError())
                }
        }
    }

    fun downloadUpdate(update: AppUpdate) {
        if (_updateState.value is UpdateUiState.Downloading) {
            return
        }
        _updateState.value = UpdateUiState.Downloading(update, 0f)
        viewModelScope.launch {
            updateRepository
                .downloadApk(update) { progress ->
                    _updateState.value = UpdateUiState.Downloading(update, progress)
                }.onSuccess { apk ->
                    _updateState.value = UpdateUiState.Ready(update, apk)
                }.onFailure { error ->
                    _updateState.value = UpdateUiState.Failed(error.toDataError())
                }
        }
    }

    private fun Throwable.toDataError(): DataError = (this as? WeatherProviderException)?.error ?: DataError.Network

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
        viewModel { SettingsViewModel(get(), get(), get()) }
    }
