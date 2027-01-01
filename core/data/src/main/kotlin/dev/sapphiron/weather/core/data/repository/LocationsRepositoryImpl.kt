package dev.sapphiron.weather.core.data.repository

import dev.sapphiron.weather.core.data.db.GeocodingCacheDao
import dev.sapphiron.weather.core.data.db.GeocodingCacheEntity
import dev.sapphiron.weather.core.data.db.LocationDao
import dev.sapphiron.weather.domain.model.CoordinateCandidate
import dev.sapphiron.weather.domain.model.CoordinateParser
import dev.sapphiron.weather.domain.model.Location
import dev.sapphiron.weather.domain.model.LocationSearchResult
import dev.sapphiron.weather.domain.provider.GeocodingProvider
import dev.sapphiron.weather.domain.provider.ReverseGeocodedPlace
import dev.sapphiron.weather.domain.provider.ReverseGeocodingProvider
import dev.sapphiron.weather.domain.repository.LocationsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.time.Clock
import java.time.Duration
import java.time.Instant

class LocationsRepositoryImpl(
    private val locationDao: LocationDao,
    private val geocodingCacheDao: GeocodingCacheDao,
    private val geocodingProvider: GeocodingProvider,
    private val reverseGeocodingProvider: ReverseGeocodingProvider,
    private val json: Json,
    private val clock: Clock,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : LocationsRepository {
    override fun observeLocations(): Flow<List<Location>> = locationDao.observeLocations()

    override fun observePrimaryLocation(): Flow<Location?> = locationDao.observePrimaryLocation()

    override suspend fun search(query: String): Result<List<LocationSearchResult>> =
        withContext(ioDispatcher) {
            val normalized = query.trim().lowercase()
            if (normalized.length < MIN_QUERY_LENGTH) {
                return@withContext Result.success(emptyList())
            }
            val now = clock.instant()
            val cached = geocodingCacheDao.get(normalized, LANGUAGE)
            if (cached != null && isCacheValid(cached.fetchedAt, now)) {
                val decoded = decodeResults(cached.payload)
                if (decoded != null) {
                    return@withContext Result.success(decoded)
                }
            }
            val coordinateCandidates = CoordinateParser.parse(query)
            if (coordinateCandidates.isNotEmpty()) {
                return@withContext searchCoordinates(normalized, coordinateCandidates, now)
            }
            geocodingProvider.search(normalized, LANGUAGE).fold(
                onSuccess = { results ->
                    val sorted = results.sortedByDescending { it.countryCode == "RU" }
                    cacheResults(normalized, sorted, now)
                    Result.success(sorted)
                },
                onFailure = { Result.failure(it) },
            )
        }

    private suspend fun searchCoordinates(
        query: String,
        candidates: List<CoordinateCandidate>,
        now: Instant,
    ): Result<List<LocationSearchResult>> {
        val found = mutableListOf<ReverseGeocodedPlace>()
        var firstFailure: Throwable? = null
        candidates.forEachIndexed { index, candidate ->
            if (index > 0) {
                delay(NOMINATIM_SPACING_MS)
            }
            reverseGeocodingProvider.reverse(candidate.latitude, candidate.longitude, LANGUAGE).fold(
                onSuccess = { place -> if (place != null) found += place },
                onFailure = { failure -> if (firstFailure == null) firstFailure = failure },
            )
        }
        if (found.isEmpty()) {
            return firstFailure?.let { Result.failure(it) } ?: Result.success(emptyList())
        }
        val results =
            found
                .sortedByDescending { it.importance }
                .map { it.location }
                .distinctBy { "${it.name}|${it.admin1}|${it.country}|${it.latitude}|${it.longitude}" }
        cacheResults(query, results, now)
        return Result.success(results)
    }

    private suspend fun cacheResults(
        query: String,
        results: List<LocationSearchResult>,
        now: Instant,
    ) {
        geocodingCacheDao.upsert(
            GeocodingCacheEntity(
                query = query,
                language = LANGUAGE,
                fetchedAt = now.toEpochMilli(),
                payload =
                    json.encodeToString(
                        ListSerializer(LocationSearchResult.serializer()),
                        results,
                    ),
            ),
        )
    }

    override suspend fun add(location: Location) {
        withContext(ioDispatcher) { locationDao.upsert(location) }
    }

    override suspend fun remove(locationId: String) {
        withContext(ioDispatcher) { locationDao.deleteById(locationId) }
    }

    override suspend fun setPrimary(locationId: String) {
        withContext(ioDispatcher) { locationDao.setPrimary(locationId) }
    }

    private fun isCacheValid(
        fetchedAtMillis: Long,
        now: Instant,
    ): Boolean = Duration.between(Instant.ofEpochMilli(fetchedAtMillis), now) < CACHE_TTL

    private fun decodeResults(payload: String): List<LocationSearchResult>? =
        try {
            json.decodeFromString(ListSerializer(LocationSearchResult.serializer()), payload)
        } catch (e: IllegalArgumentException) {
            null
        }

    private companion object {
        const val LANGUAGE = "ru"
        const val MIN_QUERY_LENGTH = 2
        const val NOMINATIM_SPACING_MS = 1_100L
        val CACHE_TTL: Duration = Duration.ofDays(30)
    }
}
