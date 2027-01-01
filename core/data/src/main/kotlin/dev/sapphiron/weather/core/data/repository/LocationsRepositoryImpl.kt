package dev.sapphiron.weather.core.data.repository

import dev.sapphiron.weather.core.data.db.GeocodingCacheDao
import dev.sapphiron.weather.core.data.db.GeocodingCacheEntity
import dev.sapphiron.weather.core.data.db.LocationDao
import dev.sapphiron.weather.domain.model.CoordinateParseResult
import dev.sapphiron.weather.domain.model.CoordinateParser
import dev.sapphiron.weather.domain.model.Location
import dev.sapphiron.weather.domain.model.LocationSearchResult
import dev.sapphiron.weather.domain.provider.GeocodingProvider
import dev.sapphiron.weather.domain.provider.LanguageProvider
import dev.sapphiron.weather.domain.provider.ReverseGeocodingProvider
import dev.sapphiron.weather.domain.repository.LocationsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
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
    private val languageProvider: LanguageProvider,
    private val json: Json,
    private val clock: Clock,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : LocationsRepository {
    override fun observeLocations(): Flow<List<Location>> =
        locationDao.observeLocations().map { locations -> locations.map(::normalize) }

    override fun observePrimaryLocation(): Flow<Location?> =
        locationDao.observePrimaryLocation().map { it?.let(::normalize) }

    private fun normalize(location: Location): Location =
        if (location.id == CURRENT_LOCATION_ID && location.name == LEGACY_CURRENT_LOCATION_NAME) {
            location.copy(name = "")
        } else {
            location
        }

    override suspend fun search(query: String): Result<List<LocationSearchResult>> =
        withContext(ioDispatcher) {
            val normalized = query.trim().lowercase()
            if (normalized.length < MIN_QUERY_LENGTH) {
                return@withContext Result.success(emptyList())
            }
            val now = clock.instant()
            val language = languageProvider.currentLanguage()
            val coordinate = CoordinateParser.parse(query)
            val cacheKey = if (coordinate is CoordinateParseResult.Parsed) "coord:v2:$normalized" else normalized
            val cached = geocodingCacheDao.get(cacheKey, language)
            if (cached != null && isCacheValid(cached.fetchedAt, now)) {
                val decoded = decodeResults(cached.payload)
                if (decoded != null) {
                    return@withContext Result.success(decoded)
                }
            }
            if (coordinate is CoordinateParseResult.Parsed) {
                return@withContext searchCoordinates(cacheKey, coordinate, language, now)
            }
            geocodingProvider.search(normalized, language).fold(
                onSuccess = { results ->
                    val sorted = results.sortedByDescending { it.countryCode == "RU" }
                    cacheResults(normalized, language, sorted, now)
                    Result.success(sorted)
                },
                onFailure = { Result.failure(it) },
            )
        }

    private suspend fun searchCoordinates(
        query: String,
        coordinate: CoordinateParseResult.Parsed,
        language: String,
        now: Instant,
    ): Result<List<LocationSearchResult>> =
        reverseGeocodingProvider
            .reverse(coordinate.latitude, coordinate.longitude, language)
            .fold(
                onSuccess = { place ->
                    val results = listOfNotNull(place)
                    if (results.isNotEmpty()) {
                        cacheResults(query, language, results, now)
                    }
                    Result.success(results)
                },
                onFailure = { Result.failure(it) },
            )

    private suspend fun cacheResults(
        query: String,
        language: String,
        results: List<LocationSearchResult>,
        now: Instant,
    ) {
        geocodingCacheDao.upsert(
            GeocodingCacheEntity(
                query = query,
                language = language,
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
        withContext(ioDispatcher) {
            val target = locationDao.getLocation(locationId) ?: return@withContext
            if (target.id == CURRENT_LOCATION_ID) {
                return@withContext
            }
            val remaining = locationDao.getLocations().filterNot { it.id == locationId }
            if (remaining.isEmpty()) {
                return@withContext
            }
            if (target.isPrimary) {
                val fallback =
                    remaining.firstOrNull { it.id == CURRENT_LOCATION_ID }
                        ?: remaining.first()
                locationDao.setPrimary(fallback.id)
            }
            locationDao.deleteById(locationId)
        }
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
        const val MIN_QUERY_LENGTH = 2
        const val CURRENT_LOCATION_ID = "current"
        const val LEGACY_CURRENT_LOCATION_NAME = "Current location"
        val CACHE_TTL: Duration = Duration.ofDays(30)
    }
}
