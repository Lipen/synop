package dev.sapphiron.weather.core.data.repository

import dev.sapphiron.weather.core.data.FakeClock
import dev.sapphiron.weather.core.data.FakeGeocodingProvider
import dev.sapphiron.weather.core.data.FakeReverseGeocodingProvider
import dev.sapphiron.weather.core.data.db.buildDatabase
import dev.sapphiron.weather.domain.model.LocationSearchResult
import dev.sapphiron.weather.domain.provider.ReverseGeocodedPlace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.Duration
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LocationsRepositoryTest {
    private val context = RuntimeEnvironment.getApplication()
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    private val clock = FakeClock(Instant.parse("2027-01-01T01:00:00Z"))

    @Test
    fun searchCachesResultsAndSortsRussiaFirst() =
        runTest {
            val db = buildDatabase(context, null)
            try {
                val fakeProvider =
                    FakeGeocodingProvider(
                        Result.success(
                            listOf(
                                LocationSearchResult(
                                    id = 3578038,
                                    name = "Санкт-Петербург",
                                    country = "Montserrat",
                                    admin1 = "Parish of Saint Peter",
                                    latitude = 16.7727,
                                    longitude = -62.21729,
                                    timezone = "America/Montserrat",
                                    countryCode = "MS",
                                ),
                                LocationSearchResult(
                                    id = 498817,
                                    name = "Санкт-Петербург",
                                    country = "Россия",
                                    admin1 = "Санкт-Петербург",
                                    latitude = 59.93863,
                                    longitude = 30.31413,
                                    timezone = "Europe/Moscow",
                                    countryCode = "RU",
                                ),
                            ),
                        ),
                    )
                val repository =
                    LocationsRepositoryImpl(
                        locationDao = db.locationDao(),
                        geocodingCacheDao = db.geocodingCacheDao(),
                        geocodingProvider = fakeProvider,
                        reverseGeocodingProvider = FakeReverseGeocodingProvider(),
                        json = json,
                        clock = clock,
                        ioDispatcher = Dispatchers.Unconfined,
                    )

                val first = repository.search("  Санкт-Петербург ").getOrThrow()
                assertEquals("RU", first.first().countryCode)
                assertEquals(1, fakeProvider.calls)
                assertEquals("санкт-петербург", fakeProvider.queries.single())

                val second = repository.search("Санкт-Петербург").getOrThrow()
                assertEquals(first, second)
                assertEquals(1, fakeProvider.calls)

                clock.advance(Duration.ofDays(31))
                repository.search("Санкт-Петербург").getOrThrow()
                assertEquals(2, fakeProvider.calls)
            } finally {
                db.close()
            }
        }

    @Test
    fun coordinateInputResolvesPlaceAndPutsMoreImportantCandidateFirst() =
        runTest {
            val db = buildDatabase(context, null)
            try {
                val geocodingProvider = FakeGeocodingProvider(Result.success(emptyList()))
                val reverseProvider =
                    FakeReverseGeocodingProvider { latitude, longitude ->
                        when (latitude to longitude) {
                            30.0 to 60.0 -> {
                                ReverseGeocodedPlace(
                                    location =
                                        LocationSearchResult(
                                            id = null,
                                            name = "دهستان نصرت آباد",
                                            country = "Иран",
                                            admin1 = "Систан и Белуджистан",
                                            latitude = latitude,
                                            longitude = longitude,
                                            timezone = "Asia/Tehran",
                                            countryCode = "IR",
                                        ),
                                    importance = 0.46,
                                )
                            }

                            60.0 to 30.0 -> {
                                ReverseGeocodedPlace(
                                    location =
                                        LocationSearchResult(
                                            id = null,
                                            name = "Санкт-Петербург",
                                            country = "Россия",
                                            admin1 = "Северо-Западный федеральный округ",
                                            latitude = latitude,
                                            longitude = longitude,
                                            timezone = "Europe/Moscow",
                                            countryCode = "RU",
                                        ),
                                    importance = 0.81,
                                )
                            }

                            else -> {
                                null
                            }
                        }
                    }
                val repository =
                    LocationsRepositoryImpl(
                        locationDao = db.locationDao(),
                        geocodingCacheDao = db.geocodingCacheDao(),
                        geocodingProvider = geocodingProvider,
                        reverseGeocodingProvider = reverseProvider,
                        json = json,
                        clock = clock,
                        ioDispatcher = Dispatchers.Unconfined,
                    )

                val results = repository.search("30 60").getOrThrow()

                assertEquals("Санкт-Петербург", results.first().name)
                assertEquals("Europe/Moscow", results.first().timezone)
                assertEquals(0, geocodingProvider.calls)
                assertEquals(
                    listOf(30.0 to 60.0, 60.0 to 30.0),
                    reverseProvider.calls,
                )

                repository.search("30 60").getOrThrow()
                assertEquals(2, reverseProvider.calls.size)
            } finally {
                db.close()
            }
        }

    @Test
    fun shortQueryDoesNotHitNetwork() =
        runTest {
            val db = buildDatabase(context, null)
            try {
                val fakeProvider = FakeGeocodingProvider(Result.success(emptyList()))
                val repository =
                    LocationsRepositoryImpl(
                        locationDao = db.locationDao(),
                        geocodingCacheDao = db.geocodingCacheDao(),
                        geocodingProvider = fakeProvider,
                        reverseGeocodingProvider = FakeReverseGeocodingProvider(),
                        json = json,
                        clock = clock,
                        ioDispatcher = Dispatchers.Unconfined,
                    )

                val result = repository.search(" С ").getOrThrow()

                assertEquals(emptyList<LocationSearchResult>(), result)
                assertEquals(0, fakeProvider.calls)
            } finally {
                db.close()
            }
        }
}
