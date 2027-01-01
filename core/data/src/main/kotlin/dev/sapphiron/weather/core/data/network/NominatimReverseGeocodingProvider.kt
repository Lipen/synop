package dev.sapphiron.weather.core.data.network

import dev.sapphiron.weather.domain.model.LocationSearchResult
import dev.sapphiron.weather.domain.provider.ReverseGeocodedPlace
import dev.sapphiron.weather.domain.provider.ReverseGeocodingProvider
import dev.sapphiron.weather.domain.provider.WeatherProviderException
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess

class NominatimReverseGeocodingProvider(
    private val client: HttpClient,
    private val nominatimBaseUrl: String = "https://nominatim.openstreetmap.org",
    private val forecastBaseUrl: String = "https://api.open-meteo.com",
) : ReverseGeocodingProvider {
    override suspend fun reverse(
        latitude: Double,
        longitude: Double,
        language: String,
    ): Result<ReverseGeocodedPlace?> =
        safeNetworkCall {
            val response =
                client.get("$nominatimBaseUrl/reverse") {
                    header(HttpHeaders.UserAgent, USER_AGENT)
                    parameter("format", "jsonv2")
                    parameter("lat", latitude)
                    parameter("lon", longitude)
                    parameter("accept-language", language)
                    parameter("zoom", ZOOM)
                }
            if (!response.status.isSuccess()) {
                throw WeatherProviderException(response.status.toDataError())
            }
            val dto = response.body<NominatimReverseDto>()
            if (dto.error != null) {
                return@safeNetworkCall null
            }
            val address = dto.address
            val name =
                listOf(
                    address?.city,
                    address?.town,
                    address?.village,
                    address?.municipality,
                    dto.name,
                    address?.state,
                    dto.displayName?.substringBefore(','),
                ).firstOrNull { !it.isNullOrBlank() } ?: return@safeNetworkCall null
            val timezone = fetchTimezone(latitude, longitude)
            ReverseGeocodedPlace(
                location =
                    LocationSearchResult(
                        id = null,
                        name = name,
                        country = address?.country,
                        admin1 = address?.state,
                        latitude = latitude,
                        longitude = longitude,
                        timezone = timezone,
                        countryCode = address?.countryCode?.uppercase(),
                    ),
                importance = dto.importance,
            )
        }

    private suspend fun fetchTimezone(
        latitude: Double,
        longitude: Double,
    ): String {
        val response =
            client.get("$forecastBaseUrl/v1/forecast") {
                parameter("latitude", latitude)
                parameter("longitude", longitude)
                parameter("timezone", "auto")
                parameter("forecast_days", 1)
                parameter("current", "temperature_2m")
            }
        if (!response.status.isSuccess()) {
            throw WeatherProviderException(response.status.toDataError())
        }
        return response.body<OpenMeteoTimezoneDto>().timezone ?: "UTC"
    }

    private companion object {
        const val USER_AGENT = "WeatherApp/0.1 (personal Android weather app)"
        const val ZOOM = 10
    }
}
