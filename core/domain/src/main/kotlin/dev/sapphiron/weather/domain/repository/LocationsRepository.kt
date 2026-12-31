package dev.sapphiron.weather.domain.repository

import dev.sapphiron.weather.domain.model.Location
import dev.sapphiron.weather.domain.model.LocationSearchResult
import kotlinx.coroutines.flow.Flow

interface LocationsRepository {
    fun observeLocations(): Flow<List<Location>>

    fun observePrimaryLocation(): Flow<Location?>

    suspend fun search(query: String): Result<List<LocationSearchResult>>

    suspend fun add(location: Location)

    suspend fun remove(locationId: String)

    suspend fun setPrimary(locationId: String)
}
