package dev.sapphiron.weather.domain.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "locations")
data class Location(
    @PrimaryKey val id: String,
    val name: String,
    val country: String?,
    val admin1: String?,
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val isPrimary: Boolean,
    val sortOrder: Int,
)

@Serializable
data class LocationSearchResult(
    val id: Long?,
    val name: String,
    val country: String?,
    val admin1: String?,
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val countryCode: String?,
)
