package dev.sapphiron.weather.domain.provider

import dev.sapphiron.weather.domain.model.LocationSearchResult

interface GeocodingProvider {
    suspend fun search(
        query: String,
        language: String,
    ): Result<List<LocationSearchResult>>
}
