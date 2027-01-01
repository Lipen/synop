package dev.sapphiron.weather.core.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class NominatimReverseDto(
    val name: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    val address: NominatimAddressDto? = null,
    val importance: Double = 0.0,
    val error: String? = null,
)

@Serializable
internal data class NominatimAddressDto(
    val city: String? = null,
    val town: String? = null,
    val village: String? = null,
    val municipality: String? = null,
    val state: String? = null,
    val country: String? = null,
    @SerialName("country_code") val countryCode: String? = null,
)

@Serializable
internal data class OpenMeteoTimezoneDto(
    val timezone: String? = null,
)
