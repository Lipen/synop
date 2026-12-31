package dev.sapphiron.weather.domain.provider

import dev.sapphiron.weather.domain.model.Location
import dev.sapphiron.weather.domain.model.WeatherSnapshot
import dev.sapphiron.weather.domain.repository.DataError
import java.time.Instant

data class ForecastRequest(
    val location: Location,
    val forecastDays: Int,
    val fetchedAt: Instant,
)

interface WeatherProvider {
    suspend fun fetchForecast(request: ForecastRequest): Result<WeatherSnapshot>
}

class WeatherProviderException(
    val error: DataError,
) : Exception()
