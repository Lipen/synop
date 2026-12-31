package dev.sapphiron.weather.core.data.network

import dev.sapphiron.weather.domain.provider.WeatherProviderException
import dev.sapphiron.weather.domain.repository.DataError
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import java.io.IOException
import java.net.SocketTimeoutException

internal suspend fun <T> safeNetworkCall(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: WeatherProviderException) {
        Result.failure(e)
    } catch (e: HttpRequestTimeoutException) {
        Result.failure(WeatherProviderException(DataError.Timeout))
    } catch (e: SocketTimeoutException) {
        Result.failure(WeatherProviderException(DataError.Timeout))
    } catch (e: SerializationException) {
        Result.failure(WeatherProviderException(DataError.Malformed))
    } catch (e: IllegalArgumentException) {
        Result.failure(WeatherProviderException(DataError.Malformed))
    } catch (e: IOException) {
        Result.failure(WeatherProviderException(DataError.Network))
    } catch (e: Exception) {
        Result.failure(WeatherProviderException(DataError.Network))
    }

internal fun HttpStatusCode.toDataError(): DataError =
    when {
        this == HttpStatusCode.TooManyRequests -> DataError.RateLimited
        value >= 500 -> DataError.Server(value)
        else -> DataError.Network
    }
