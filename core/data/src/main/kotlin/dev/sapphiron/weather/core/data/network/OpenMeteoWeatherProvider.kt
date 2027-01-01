package dev.sapphiron.weather.core.data.network

import dev.sapphiron.weather.domain.model.Location
import dev.sapphiron.weather.domain.model.SeasonalDay
import dev.sapphiron.weather.domain.model.WeatherSnapshot
import dev.sapphiron.weather.domain.provider.ForecastRequest
import dev.sapphiron.weather.domain.provider.WeatherProvider
import dev.sapphiron.weather.domain.provider.WeatherProviderException
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.time.Instant

class OpenMeteoWeatherProvider(
    private val client: HttpClient,
    private val baseUrl: String = "https://api.open-meteo.com",
    private val seasonalBaseUrl: String = "https://seasonal-api.open-meteo.com",
) : WeatherProvider {
    override suspend fun fetchForecast(request: ForecastRequest): Result<WeatherSnapshot> =
        safeNetworkCall {
            val location = request.location
            coroutineScope {
                val seasonal = async { fetchSeasonal(location, request.fetchedAt) }
                val response =
                    client.get("$baseUrl/v1/forecast") {
                        parameter("latitude", location.latitude)
                        parameter("longitude", location.longitude)
                        parameter("current", CURRENT_FIELDS)
                        parameter("hourly", HOURLY_FIELDS)
                        parameter("daily", DAILY_FIELDS)
                        parameter("timezone", location.timezone)
                        parameter("forecast_days", request.forecastDays)
                        parameter("past_days", 1)
                        parameter("wind_speed_unit", "ms")
                    }
                if (!response.status.isSuccess()) {
                    throw WeatherProviderException(response.status.toDataError())
                }
                val snapshot = response.body<OpenMeteoResponse>().toWeatherSnapshot(location, request.fetchedAt)
                snapshot.copy(seasonal = seasonal.await())
            }
        }

    private suspend fun fetchSeasonal(
        location: Location,
        fetchedAt: Instant,
    ): List<SeasonalDay> =
        try {
            val response =
                client.get("$seasonalBaseUrl/v1/seasonal") {
                    parameter("latitude", location.latitude)
                    parameter("longitude", location.longitude)
                    parameter("daily", SEASONAL_FIELDS)
                    parameter("timezone", location.timezone)
                    parameter("forecast_days", SEASONAL_DAYS)
                }
            if (!response.status.isSuccess()) {
                emptyList()
            } else {
                val days = response.body<OpenMeteoSeasonalResponse>().toSeasonalDays()
                val today = fetchedAt.atZone(java.time.ZoneId.of(location.timezone)).toLocalDate()
                days.filter { !it.date.isBefore(today) }.take(SEASONAL_DAYS)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }

    private companion object {
        const val CURRENT_FIELDS =
            "temperature_2m,apparent_temperature,relative_humidity_2m,dew_point_2m," +
                "pressure_msl,wind_speed_10m,wind_direction_10m,wind_gusts_10m," +
                "cloud_cover,precipitation,weather_code,is_day"

        const val HOURLY_FIELDS =
            "temperature_2m,apparent_temperature,relative_humidity_2m,dew_point_2m," +
                "pressure_msl,precipitation_probability,precipitation,weather_code," +
                "cloud_cover,wind_speed_10m,wind_direction_10m,wind_gusts_10m,is_day,uv_index"

        const val DAILY_FIELDS =
            "weather_code,temperature_2m_max,temperature_2m_min," +
                "apparent_temperature_max,apparent_temperature_min,precipitation_sum," +
                "precipitation_hours,precipitation_probability_max,wind_speed_10m_max," +
                "wind_gusts_10m_max,wind_direction_10m_dominant,uv_index_max,sunrise,sunset"

        const val SEASONAL_FIELDS = "temperature_2m_max,temperature_2m_min,precipitation_sum"
        const val SEASONAL_DAYS = 30
    }
}
