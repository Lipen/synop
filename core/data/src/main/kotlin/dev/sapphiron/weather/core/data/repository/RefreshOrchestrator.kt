package dev.sapphiron.weather.core.data.repository

import dev.sapphiron.weather.core.data.db.LocationDao
import dev.sapphiron.weather.core.data.db.WeatherDao
import dev.sapphiron.weather.core.data.db.WeatherSnapshotEntity
import dev.sapphiron.weather.domain.model.WeatherSnapshot
import dev.sapphiron.weather.domain.provider.ForecastRequest
import dev.sapphiron.weather.domain.provider.WeatherProvider
import dev.sapphiron.weather.domain.provider.WeatherProviderException
import dev.sapphiron.weather.domain.repository.DataError
import dev.sapphiron.weather.domain.repository.RefreshResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

class RefreshOrchestrator(
    private val weatherDao: WeatherDao,
    private val locationDao: LocationDao,
    private val provider: WeatherProvider,
    private val json: Json,
    private val clock: Clock,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val mutexes = ConcurrentHashMap<String, Mutex>()

    suspend fun refresh(
        locationId: String,
        force: Boolean,
    ): RefreshResult =
        withContext(ioDispatcher) {
            mutexes.computeIfAbsent(locationId) { Mutex() }.withLock {
                val location =
                    locationDao.getLocation(locationId)
                        ?: return@withLock RefreshResult.Failure(DataError.NoLocation)
                val existing = weatherDao.getSnapshot(locationId)
                val now = clock.instant()
                if (!force && existing != null && isFreshEnough(existing.fetchedAt, now)) {
                    return@withLock RefreshResult.Skipped
                }
                val fetchedAt = clock.instant()
                val request =
                    ForecastRequest(
                        location = location,
                        forecastDays = FORECAST_DAYS,
                        fetchedAt = fetchedAt,
                    )
                provider.fetchForecast(request).fold(
                    onSuccess = { snapshot ->
                        weatherDao.upsertSnapshot(
                            WeatherSnapshotEntity(
                                locationId = locationId,
                                fetchedAt = snapshot.fetchedAt.toEpochMilli(),
                                payload = json.encodeToString(WeatherSnapshot.serializer(), snapshot),
                            ),
                        )
                        RefreshResult.Success(snapshot.fetchedAt)
                    },
                    onFailure = { error ->
                        val dataError =
                            (error as? WeatherProviderException)?.error ?: DataError.Network
                        RefreshResult.Failure(dataError)
                    },
                )
            }
        }

    private fun isFreshEnough(
        fetchedAtMillis: Long,
        now: Instant,
    ): Boolean = Duration.between(Instant.ofEpochMilli(fetchedAtMillis), now) < MIN_REFRESH_INTERVAL

    private companion object {
        const val FORECAST_DAYS = 15
        val MIN_REFRESH_INTERVAL: Duration = Duration.ofSeconds(60)
    }
}
