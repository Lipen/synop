package dev.sapphiron.weather.domain.provider

import dev.sapphiron.weather.domain.model.LocationSearchResult

interface ReverseGeocodingProvider {
    suspend fun reverse(
        latitude: Double,
        longitude: Double,
        language: String,
    ): Result<LocationSearchResult?>
}
