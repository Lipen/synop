package dev.sapphiron.weather.feature.weather

import dev.sapphiron.weather.domain.model.CurrentWeather
import dev.sapphiron.weather.domain.model.Location
import dev.sapphiron.weather.domain.model.LocationSearchResult
import dev.sapphiron.weather.domain.model.WeatherCondition
import dev.sapphiron.weather.domain.model.WeatherSnapshot
import dev.sapphiron.weather.domain.repository.LocationsRepository
import dev.sapphiron.weather.domain.repository.RefreshResult
import dev.sapphiron.weather.domain.repository.WeatherRepository
import dev.sapphiron.weather.domain.settings.Settings
import dev.sapphiron.weather.domain.settings.SettingsRepository
import dev.sapphiron.weather.domain.surfaces.SurfaceUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherViewModelTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialRefreshLoadsSnapshotAndUpdatesSurfaces() =
        runTest {
            val fetchedAt = Instant.parse("2027-01-01T01:00:00Z")
            val snapshot =
                WeatherSnapshot(
                    locationId = "default-spb",
                    fetchedAt = fetchedAt,
                    headlineModel = "best_match",
                    current =
                        CurrentWeather(
                            time = fetchedAt,
                            temperatureC = 4.1,
                            feelsLikeC = -0.7,
                            condition = WeatherCondition.DRIZZLE,
                            isDay = false,
                            humidityPercent = 89,
                            dewPointC = 2.5,
                            pressureHpa = 999.0,
                            windMs = 6.0,
                            windDirDeg = 170,
                            windGustMs = 11.3,
                            cloudCoverPercent = 100,
                            precipitationMm = 0.03,
                        ),
                    hourly = emptyList(),
                    daily = emptyList(),
                )
            val weatherRepository = FakeWeatherRepository(snapshot)
            val surfaceUpdater = FakeSurfaceUpdater()
            val viewModel =
                WeatherViewModel(
                    weatherRepository = weatherRepository,
                    locationsRepository = FakeLocationsRepository(),
                    settingsRepository = FakeSettingsRepository(),
                    clock = Clock.fixed(fetchedAt, ZoneOffset.UTC),
                    surfaceUpdater = surfaceUpdater,
                )

            val state = viewModel.uiState.first { it.snapshot != null }

            assertNotNull(state.snapshot)
            assertEquals("Санкт-Петербург", state.location?.name)
            assertEquals(1, weatherRepository.refreshCalls)
            assertEquals(1, surfaceUpdater.updates)
        }
}

private class FakeWeatherRepository(
    private val snapshot: WeatherSnapshot,
) : WeatherRepository {
    private val state = MutableStateFlow<WeatherSnapshot?>(null)
    var refreshCalls: Int = 0
        private set

    override fun observeWeather(locationId: String): Flow<WeatherSnapshot?> = state

    override fun observePrimaryWeather(): Flow<WeatherSnapshot?> = state

    override suspend fun refresh(
        locationId: String,
        force: Boolean,
    ): RefreshResult {
        refreshCalls += 1
        state.value = snapshot
        return RefreshResult.Success(snapshot.fetchedAt)
    }
}

private class FakeLocationsRepository : LocationsRepository {
    private val location =
        MutableStateFlow(
            Location(
                id = "default-spb",
                name = "Санкт-Петербург",
                country = "Россия",
                admin1 = "Санкт-Петербург",
                latitude = 59.9386,
                longitude = 30.3141,
                timezone = "Europe/Moscow",
                isPrimary = true,
                sortOrder = 0,
            ),
        )

    override fun observeLocations(): Flow<List<Location>> = location.map { listOf(it) }

    override fun observePrimaryLocation(): Flow<Location?> = location

    override suspend fun search(query: String): Result<List<LocationSearchResult>> = Result.success(emptyList())

    override suspend fun add(location: Location) = Unit

    override suspend fun remove(locationId: String) = Unit

    override suspend fun setPrimary(locationId: String) = Unit
}

private class FakeSettingsRepository : SettingsRepository {
    override val settings: Flow<Settings> = MutableStateFlow(Settings())

    override suspend fun update(transform: (Settings) -> Settings) = Unit
}

private class FakeSurfaceUpdater : SurfaceUpdater {
    var updates: Int = 0
        private set

    override suspend fun updateAll() {
        updates += 1
    }

    override suspend fun rescheduleRefresh(intervalMinutes: Int) = Unit
}
