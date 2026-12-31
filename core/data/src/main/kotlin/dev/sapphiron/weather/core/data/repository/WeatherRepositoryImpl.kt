package dev.sapphiron.weather.core.data.repository

import dev.sapphiron.weather.core.data.db.LocationDao
import dev.sapphiron.weather.core.data.db.WeatherDao
import dev.sapphiron.weather.core.data.db.WeatherSnapshotEntity
import dev.sapphiron.weather.domain.model.WeatherSnapshot
import dev.sapphiron.weather.domain.repository.RefreshResult
import dev.sapphiron.weather.domain.repository.WeatherRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

class WeatherRepositoryImpl(
    private val weatherDao: WeatherDao,
    private val locationDao: LocationDao,
    private val orchestrator: RefreshOrchestrator,
    private val json: Json,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : WeatherRepository {
    override fun observeWeather(locationId: String): Flow<WeatherSnapshot?> =
        weatherDao
            .observeSnapshot(locationId)
            .map { entity -> entity?.toSnapshot() }
            .flowOn(ioDispatcher)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observePrimaryWeather(): Flow<WeatherSnapshot?> =
        locationDao
            .observePrimaryLocation()
            .flatMapLatest { location ->
                if (location == null) {
                    flowOf(null)
                } else {
                    observeWeather(location.id)
                }
            }.flowOn(ioDispatcher)

    override suspend fun refresh(
        locationId: String,
        force: Boolean,
    ): RefreshResult = orchestrator.refresh(locationId, force)

    private fun WeatherSnapshotEntity.toSnapshot(): WeatherSnapshot? =
        try {
            json.decodeFromString(WeatherSnapshot.serializer(), payload)
        } catch (e: IllegalArgumentException) {
            null
        }
}
