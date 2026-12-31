package dev.sapphiron.weather.core.data.network

import dev.sapphiron.weather.domain.model.LocationSearchResult
import dev.sapphiron.weather.domain.provider.GeocodingProvider
import dev.sapphiron.weather.domain.provider.WeatherProviderException
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.isSuccess

class OpenMeteoGeocodingProvider(
    private val client: HttpClient,
    private val baseUrl: String = "https://geocoding-api.open-meteo.com",
) : GeocodingProvider {
    override suspend fun search(
        query: String,
        language: String,
    ): Result<List<LocationSearchResult>> =
        safeNetworkCall {
            val response =
                client.get("$baseUrl/v1/search") {
                    parameter("name", query)
                    parameter("count", 10)
                    parameter("language", language)
                    parameter("format", "json")
                }
            if (!response.status.isSuccess()) {
                throw WeatherProviderException(response.status.toDataError())
            }
            response.body<OpenMeteoGeocodingResponse>().toSearchResults()
        }
}
