package dev.sapphiron.weather.core.data.network

import dev.sapphiron.weather.domain.model.LocationSearchResult

internal fun NominatimReverseDto.toLocationSearchResult(
    latitude: Double,
    longitude: Double,
    timezone: String,
): LocationSearchResult? {
    if (error != null) {
        return null
    }
    val address = address
    val name =
        listOf(
            address?.city,
            address?.town,
            address?.village,
            address?.municipality,
            this.name,
            address?.state,
            displayName?.substringBefore(','),
        ).firstOrNull { !it.isNullOrBlank() } ?: return null
    return LocationSearchResult(
        id = null,
        name = name,
        country = address?.country,
        admin1 = address?.state,
        latitude = latitude,
        longitude = longitude,
        timezone = timezone,
        countryCode = address?.countryCode?.uppercase(),
    )
}
