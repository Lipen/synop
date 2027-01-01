package dev.sapphiron.weather.domain.provider

import dev.sapphiron.weather.domain.model.LocationSearchResult

data class ReverseGeocodedPlace(
    val location: LocationSearchResult,
    val importance: Double,
)

interface ReverseGeocodingProvider {
    suspend fun reverse(
        latitude: Double,
        longitude: Double,
        language: String,
    ): Result<ReverseGeocodedPlace?>
}
