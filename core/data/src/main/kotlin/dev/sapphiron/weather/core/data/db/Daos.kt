package dev.sapphiron.weather.core.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import dev.sapphiron.weather.domain.model.Location
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherDao {
    @Query("SELECT * FROM weather_snapshots WHERE locationId = :locationId")
    fun observeSnapshot(locationId: String): Flow<WeatherSnapshotEntity?>

    @Query("SELECT * FROM weather_snapshots WHERE locationId = :locationId")
    suspend fun getSnapshot(locationId: String): WeatherSnapshotEntity?

    @Upsert
    suspend fun upsertSnapshot(snapshot: WeatherSnapshotEntity)
}

@Dao
interface LocationDao {
    @Query("SELECT * FROM locations ORDER BY sortOrder, name")
    fun observeLocations(): Flow<List<Location>>

    @Query("SELECT * FROM locations WHERE isPrimary = 1 LIMIT 1")
    fun observePrimaryLocation(): Flow<Location?>

    @Query("SELECT * FROM locations WHERE isPrimary = 1 LIMIT 1")
    suspend fun getPrimaryLocation(): Location?

    @Query("SELECT * FROM locations WHERE id = :id")
    suspend fun getLocation(id: String): Location?

    @Query("SELECT * FROM locations ORDER BY sortOrder, name")
    suspend fun getLocations(): List<Location>

    @Upsert
    suspend fun upsert(location: Location)

    @Query("DELETE FROM locations WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE locations SET isPrimary = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun setPrimary(id: String)
}

@Dao
interface GeocodingCacheDao {
    @Query("SELECT * FROM geocoding_cache WHERE query = :query AND language = :language")
    suspend fun get(
        query: String,
        language: String,
    ): GeocodingCacheEntity?

    @Upsert
    suspend fun upsert(entry: GeocodingCacheEntity)
}
