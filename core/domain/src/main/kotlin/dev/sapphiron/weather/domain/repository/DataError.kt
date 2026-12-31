package dev.sapphiron.weather.domain.repository

import java.time.Instant

sealed interface DataError {
    data object Network : DataError

    data object Timeout : DataError

    data object RateLimited : DataError

    data class Server(
        val code: Int,
    ) : DataError

    data object Malformed : DataError

    data object NoLocation : DataError
}

sealed interface RefreshResult {
    data class Success(
        val fetchedAt: Instant,
    ) : RefreshResult

    data object Skipped : RefreshResult

    data class Failure(
        val error: DataError,
    ) : RefreshResult
}
