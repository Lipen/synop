package dev.sapphiron.weather.feature.locations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.sapphiron.weather.domain.model.CoordinateParseResult
import dev.sapphiron.weather.domain.model.CoordinateParser
import dev.sapphiron.weather.domain.model.Location
import dev.sapphiron.weather.domain.model.LocationSearchResult
import dev.sapphiron.weather.domain.provider.WeatherProviderException
import dev.sapphiron.weather.domain.repository.DataError
import dev.sapphiron.weather.domain.repository.LocationsRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module
import java.time.ZoneId

data class LocationsUiState(
    val locations: List<Location> = emptyList(),
    val query: String = "",
    val results: List<LocationSearchResult> = emptyList(),
    val isSearching: Boolean = false,
    val searchError: DataError? = null,
    val coordinateInput: CoordinateParseResult = CoordinateParseResult.NotCoordinates,
)

@OptIn(FlowPreview::class)
class LocationsViewModel(
    private val locationsRepository: LocationsRepository,
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val results = MutableStateFlow<List<LocationSearchResult>>(emptyList())
    private val isSearching = MutableStateFlow(false)
    private val searchError = MutableStateFlow<DataError?>(null)

    val uiState: StateFlow<LocationsUiState> =
        combine(
            locationsRepository.observeLocations(),
            query,
            results,
            isSearching,
            searchError,
        ) { locations, query, results, isSearching, searchError ->
            LocationsUiState(
                locations = locations,
                query = query,
                results = results,
                isSearching = isSearching,
                searchError = searchError,
                coordinateInput = CoordinateParser.parse(query),
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LocationsUiState(),
        )

    init {
        viewModelScope.launch {
            query
                .debounce { value ->
                    if (CoordinateParser.parse(value) is CoordinateParseResult.Parsed) {
                        COORDINATE_DEBOUNCE_MS
                    } else {
                        SEARCH_DEBOUNCE_MS
                    }
                }.distinctUntilChanged()
                .collectLatest { value ->
                    val coordinate = CoordinateParser.parse(value)
                    if (coordinate is CoordinateParseResult.Invalid || value.trim().length < 2) {
                        results.value = emptyList()
                        searchError.value = null
                        isSearching.value = false
                        return@collectLatest
                    }
                    isSearching.value = true
                    locationsRepository.search(value).fold(
                        onSuccess = { found ->
                            results.value = found
                            searchError.value = null
                        },
                        onFailure = { failure ->
                            results.value = emptyList()
                            searchError.value =
                                (failure as? WeatherProviderException)?.error ?: DataError.Network
                        },
                    )
                    isSearching.value = false
                }
        }
    }

    fun onQueryChange(value: String) {
        query.value = value
        results.value = emptyList()
        searchError.value = null
        val coordinate = CoordinateParser.parse(value)
        isSearching.value =
            value.trim().length >= 2 && coordinate !is CoordinateParseResult.Invalid
    }

    fun clearSearch() {
        query.value = ""
        results.value = emptyList()
        searchError.value = null
        isSearching.value = false
    }

    fun addSearchResult(result: LocationSearchResult) {
        viewModelScope.launch {
            val id = "geo-${result.id ?: "${result.latitude}-${result.longitude}"}"
            val existing =
                uiState.value.locations.firstOrNull { location ->
                    location.id == id ||
                        (
                            kotlin.math.abs(location.latitude - result.latitude) < 1e-4 &&
                                kotlin.math.abs(location.longitude - result.longitude) < 1e-4
                        )
                }
            if (existing != null) {
                locationsRepository.setPrimary(existing.id)
                clearSearch()
                return@launch
            }
            val nextOrder = (uiState.value.locations.maxOfOrNull { it.sortOrder } ?: -1) + 1
            val location =
                Location(
                    id = id,
                    name = result.name,
                    country = result.country,
                    admin1 = result.admin1,
                    latitude = result.latitude,
                    longitude = result.longitude,
                    timezone = result.timezone,
                    isPrimary = false,
                    sortOrder = nextOrder,
                )
            locationsRepository.add(location)
            locationsRepository.setPrimary(location.id)
            clearSearch()
        }
    }

    fun addCurrentLocation(
        latitude: Double,
        longitude: Double,
    ) {
        viewModelScope.launch {
            val existing = uiState.value.locations.firstOrNull { it.id == CURRENT_LOCATION_ID }
            val nextOrder = (uiState.value.locations.maxOfOrNull { it.sortOrder } ?: -1) + 1
            val location =
                Location(
                    id = CURRENT_LOCATION_ID,
                    name = "Current location",
                    country = null,
                    admin1 = null,
                    latitude = latitude,
                    longitude = longitude,
                    timezone = ZoneId.systemDefault().id,
                    isPrimary = false,
                    sortOrder = existing?.sortOrder ?: nextOrder,
                )
            locationsRepository.add(location)
            locationsRepository.setPrimary(location.id)
        }
    }

    fun setPrimary(location: Location) {
        viewModelScope.launch { locationsRepository.setPrimary(location.id) }
    }

    fun remove(location: Location) {
        if (location.id == CURRENT_LOCATION_ID) {
            return
        }
        viewModelScope.launch {
            if (location.isPrimary) {
                val fallback = nextPrimaryAfterRemoval(uiState.value.locations, location)
                if (fallback != null) {
                    locationsRepository.setPrimary(fallback.id)
                }
            }
            locationsRepository.remove(location.id)
        }
    }

    private companion object {
        const val CURRENT_LOCATION_ID = "current"
        const val SEARCH_DEBOUNCE_MS = 400L
        const val COORDINATE_DEBOUNCE_MS = 1_200L
    }
}

internal fun nextPrimaryAfterRemoval(
    locations: List<Location>,
    removed: Location,
): Location? {
    val remaining = locations.filterNot { it.id == removed.id }
    return remaining.firstOrNull { it.id == "current" } ?: remaining.firstOrNull()
}

val locationsModule =
    module {
        viewModel { LocationsViewModel(get()) }
    }
