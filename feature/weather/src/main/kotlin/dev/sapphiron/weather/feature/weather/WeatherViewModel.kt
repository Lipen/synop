package dev.sapphiron.weather.feature.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.sapphiron.weather.domain.model.Freshness
import dev.sapphiron.weather.domain.model.Location
import dev.sapphiron.weather.domain.model.WeatherSnapshot
import dev.sapphiron.weather.domain.repository.DataError
import dev.sapphiron.weather.domain.repository.LocationsRepository
import dev.sapphiron.weather.domain.repository.RefreshResult
import dev.sapphiron.weather.domain.repository.WeatherRepository
import dev.sapphiron.weather.domain.settings.Settings
import dev.sapphiron.weather.domain.settings.SettingsRepository
import dev.sapphiron.weather.domain.surfaces.SurfaceUpdater
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module
import java.time.Clock
import java.time.Duration

data class WeatherUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val location: Location? = null,
    val snapshot: WeatherSnapshot? = null,
    val settings: Settings = Settings(),
    val freshness: Freshness? = null,
    val error: DataError? = null,
)

class WeatherViewModel(
    private val weatherRepository: WeatherRepository,
    private val locationsRepository: LocationsRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock,
    private val surfaceUpdater: SurfaceUpdater,
) : ViewModel() {
    private val error = MutableStateFlow<DataError?>(null)
    private val isRefreshing = MutableStateFlow(false)
    private val refreshMutex = Mutex()
    private var refreshingLocationId: String? = null

    private val clockTicks: Flow<Unit> =
        flow {
            while (true) {
                emit(Unit)
                delay(30_000L)
            }
        }

    val uiState: StateFlow<WeatherUiState> =
        combine(
            locationsRepository.observePrimaryLocation(),
            weatherRepository.observePrimaryWeather(),
            settingsRepository.settings,
            error,
            isRefreshing,
        ) { location, snapshot, settings, error, isRefreshing ->
            WeatherUiState(
                isLoading = snapshot == null && error == null,
                isRefreshing = isRefreshing,
                location = location,
                snapshot = snapshot,
                settings = settings,
                error = error,
            )
        }.combine(clockTicks) { state, _ ->
            state.copy(freshness = state.snapshot?.let { Freshness.of(it.fetchedAt, clock.instant()) })
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WeatherUiState(),
        )

    init {
        viewModelScope.launch {
            locationsRepository
                .observePrimaryLocation()
                .filterNotNull()
                .collectLatest { location ->
                    error.value = null
                    val current = weatherRepository.observeWeather(location.id).first()
                    if (current == null || isOlderThanRefreshAge(current)) {
                        refreshInternal(location.id, force = false)
                    }
                }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            val locationId = locationsRepository.observePrimaryLocation().first()?.id ?: return@launch
            refreshInternal(locationId, force = true)
        }
    }

    private suspend fun refreshInternal(
        locationId: String,
        force: Boolean,
    ) {
        if (isRefreshing.value && refreshingLocationId == locationId) return
        refreshMutex.withLock {
            if (isRefreshing.value && refreshingLocationId == locationId) return
            if (locationsRepository.observePrimaryLocation().first()?.id != locationId) return
            error.value = null
            isRefreshing.value = true
            refreshingLocationId = locationId
            try {
                val result = weatherRepository.refresh(locationId, force)
                val stillPrimary = locationsRepository.observePrimaryLocation().first()?.id == locationId
                if (result is RefreshResult.Success) {
                    surfaceUpdater.updateAll()
                } else if (result is RefreshResult.Failure && stillPrimary) {
                    error.value = result.error
                }
            } finally {
                isRefreshing.value = false
                refreshingLocationId = null
            }
        }
    }

    private fun isOlderThanRefreshAge(snapshot: WeatherSnapshot): Boolean =
        Duration.between(snapshot.fetchedAt, clock.instant()) > REFRESH_AGE

    private companion object {
        val REFRESH_AGE: Duration = Duration.ofMinutes(15)
    }
}

val weatherModule =
    module {
        viewModel { WeatherViewModel(get(), get(), get(), get(), get()) }
    }
