package dev.sapphiron.weather.core.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "weather_snapshots")
data class WeatherSnapshotEntity(
    @PrimaryKey val locationId: String,
    val fetchedAt: Long,
    val payload: String,
)

@Entity(tableName = "geocoding_cache", primaryKeys = ["query", "language"])
data class GeocodingCacheEntity(
    val query: String,
    val language: String,
    val fetchedAt: Long,
    val payload: String,
)
