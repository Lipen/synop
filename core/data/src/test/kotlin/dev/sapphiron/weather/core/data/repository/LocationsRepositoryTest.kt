package dev.sapphiron.weather.core.data.repository

import dev.sapphiron.weather.core.data.FakeClock
import dev.sapphiron.weather.core.data.FakeGeocodingProvider
import dev.sapphiron.weather.core.data.FakeReverseGeocodingProvider
import dev.sapphiron.weather.core.data.db.buildDatabase
import dev.sapphiron.weather.domain.model.Location
import dev.sapphiron.weather.domain.model.LocationSearchResult
import dev.sapphiron.weather.domain.provider.LanguageProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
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
                        languageProvider = LanguageProvider { "ru" },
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
    fun coordinateInputUsesLatitudeThenLongitudeByDefault() =
        runTest {
            val db = buildDatabase(context, null)
            try {
                val geocodingProvider = FakeGeocodingProvider(Result.success(emptyList()))
                val reverseProvider =
                    FakeReverseGeocodingProvider { latitude, longitude ->
                        if (latitude == 60.0 && longitude == 30.0) {
                            LocationSearchResult(
                                id = null,
                                name = "Санкт-Петербург",
                                country = "Россия",
                                admin1 = "Северо-Западный федеральный округ",
                                latitude = latitude,
                                longitude = longitude,
                                timezone = "Europe/Moscow",
                                countryCode = "RU",
                            )
                        } else {
                            null
                        }
                    }
                val repository =
                    LocationsRepositoryImpl(
                        locationDao = db.locationDao(),
                        geocodingCacheDao = db.geocodingCacheDao(),
                        geocodingProvider = geocodingProvider,
                        reverseGeocodingProvider = reverseProvider,
                        languageProvider = LanguageProvider { "ru" },
                        json = json,
                        clock = clock,
                        ioDispatcher = Dispatchers.Unconfined,
                    )

                val results = repository.search("60 30").getOrThrow()

                assertEquals(listOf("Санкт-Петербург"), results.map { it.name })
                assertEquals("Europe/Moscow", results.single().timezone)
                assertEquals(0, geocodingProvider.calls)
                assertEquals(listOf(60.0 to 30.0), reverseProvider.calls)

                repository.search("60 30").getOrThrow()
                assertEquals(1, reverseProvider.calls.size)
            } finally {
                db.close()
            }
        }

    @Test
    fun searchUsesCurrentLanguageAndSeparatesCacheByLanguage() =
        runTest {
            val db = buildDatabase(context, null)
            try {
                var currentLanguage = "ru"
                val geocodingProvider = FakeGeocodingProvider(Result.success(emptyList()))
                val repository =
                    LocationsRepositoryImpl(
                        locationDao = db.locationDao(),
                        geocodingCacheDao = db.geocodingCacheDao(),
                        geocodingProvider = geocodingProvider,
                        reverseGeocodingProvider = FakeReverseGeocodingProvider(),
                        languageProvider = LanguageProvider { currentLanguage },
                        json = json,
                        clock = clock,
                        ioDispatcher = Dispatchers.Unconfined,
                    )

                repository.search("Paris").getOrThrow()
                currentLanguage = "en"
                repository.search("Paris").getOrThrow()

                assertEquals(listOf("ru", "en"), geocodingProvider.languages)
                assertEquals(2, geocodingProvider.calls)
            } finally {
                db.close()
            }
        }

    @Test
    fun plainNumberSearchUsesNameGeocodingNotReverseGeocoding() =
        runTest {
            val db = buildDatabase(context, null)
            try {
                val geocodingProvider =
                    FakeGeocodingProvider(
                        Result.success(
                            listOf(
                                LocationSearchResult(
                                    id = 1,
                                    name = "Berlin",
                                    country = "Germany",
                                    admin1 = "Berlin",
                                    latitude = 52.52,
                                    longitude = 13.405,
                                    timezone = "Europe/Berlin",
                                    countryCode = "DE",
                                ),
                            ),
                        ),
                    )
                val reverseProvider = FakeReverseGeocodingProvider()
                val repository =
                    LocationsRepositoryImpl(
                        locationDao = db.locationDao(),
                        geocodingCacheDao = db.geocodingCacheDao(),
                        geocodingProvider = geocodingProvider,
                        reverseGeocodingProvider = reverseProvider,
                        languageProvider = LanguageProvider { "ru" },
                        json = json,
                        clock = clock,
                        ioDispatcher = Dispatchers.Unconfined,
                    )

                val results = repository.search("10117").getOrThrow()

                assertEquals("Berlin", results.single().name)
                assertEquals(listOf("10117"), geocodingProvider.queries)
                assertEquals(emptyList<Pair<Double, Double>>(), reverseProvider.calls)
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
                        languageProvider = LanguageProvider { "ru" },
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

    @Test
    fun removingActiveSavedPlaceFallsBackToDeviceLocation() =
        runTest {
            val db = buildDatabase(context, null)
            try {
                val dao = db.locationDao()
                val repository =
                    LocationsRepositoryImpl(
                        locationDao = dao,
                        geocodingCacheDao = db.geocodingCacheDao(),
                        geocodingProvider = FakeGeocodingProvider(Result.success(emptyList())),
                        reverseGeocodingProvider = FakeReverseGeocodingProvider(),
                        languageProvider = LanguageProvider { "ru" },
                        json = json,
                        clock = clock,
                        ioDispatcher = Dispatchers.Unconfined,
                    )
                dao.upsert(location("current", primary = false))
                dao.upsert(location("berlin", primary = true))
                dao.setPrimary("berlin")

                repository.remove("berlin")

                assertEquals("current", dao.getPrimaryLocation()!!.id)
                assertEquals(null, dao.getLocation("berlin"))
            } finally {
                db.close()
            }
        }

    @Test
    fun removingActiveSavedPlaceWithoutDeviceLocationFallsBackToAnotherPlace() =
        runTest {
            val db = buildDatabase(context, null)
            try {
                val dao = db.locationDao()
                val repository =
                    LocationsRepositoryImpl(
                        locationDao = dao,
                        geocodingCacheDao = db.geocodingCacheDao(),
                        geocodingProvider = FakeGeocodingProvider(Result.success(emptyList())),
                        reverseGeocodingProvider = FakeReverseGeocodingProvider(),
                        languageProvider = LanguageProvider { "ru" },
                        json = json,
                        clock = clock,
                        ioDispatcher = Dispatchers.Unconfined,
                    )
                dao.upsert(location("berlin", primary = true))
                dao.setPrimary("berlin")

                repository.remove("berlin")

                assertEquals("default-spb", dao.getPrimaryLocation()!!.id)
                assertEquals(null, dao.getLocation("berlin"))
            } finally {
                db.close()
            }
        }

    @Test
    fun removingDeviceLocationIsIgnored() =
        runTest {
            val db = buildDatabase(context, null)
            try {
                val dao = db.locationDao()
                val repository =
                    LocationsRepositoryImpl(
                        locationDao = dao,
                        geocodingCacheDao = db.geocodingCacheDao(),
                        geocodingProvider = FakeGeocodingProvider(Result.success(emptyList())),
                        reverseGeocodingProvider = FakeReverseGeocodingProvider(),
                        languageProvider = LanguageProvider { "ru" },
                        json = json,
                        clock = clock,
                        ioDispatcher = Dispatchers.Unconfined,
                    )
                dao.upsert(location("current", primary = false))

                repository.remove("current")

                assertEquals("default-spb", dao.getPrimaryLocation()!!.id)
                assertEquals(setOf("default-spb", "current"), dao.getLocations().map { it.id }.toSet())
            } finally {
                db.close()
            }
        }

    @Test
    fun removingLastPlaceIsIgnored() =
        runTest {
            val db = buildDatabase(context, null)
            try {
                val dao = db.locationDao()
                val repository =
                    LocationsRepositoryImpl(
                        locationDao = dao,
                        geocodingCacheDao = db.geocodingCacheDao(),
                        geocodingProvider = FakeGeocodingProvider(Result.success(emptyList())),
                        reverseGeocodingProvider = FakeReverseGeocodingProvider(),
                        languageProvider = LanguageProvider { "ru" },
                        json = json,
                        clock = clock,
                        ioDispatcher = Dispatchers.Unconfined,
                    )

                repository.remove("default-spb")

                assertEquals("default-spb", dao.getPrimaryLocation()!!.id)
                assertEquals(listOf("default-spb"), dao.getLocations().map { it.id })
            } finally {
                db.close()
            }
        }

    @Test
    fun legacyCurrentLocationPlaceholderNameIsReadAsUnresolved() =
        runTest {
            val db = buildDatabase(context, null)
            try {
                val dao = db.locationDao()
                val repository =
                    LocationsRepositoryImpl(
                        locationDao = dao,
                        geocodingCacheDao = db.geocodingCacheDao(),
                        geocodingProvider = FakeGeocodingProvider(Result.success(emptyList())),
                        reverseGeocodingProvider = FakeReverseGeocodingProvider(),
                        languageProvider = LanguageProvider { "ru" },
                        json = json,
                        clock = clock,
                        ioDispatcher = Dispatchers.Unconfined,
                    )
                dao.upsert(location("current", primary = false).copy(name = "Current location"))

                val device =
                    repository
                        .observeLocations()
                        .first()
                        .first { it.id == "current" }

                assertEquals("", device.name)
            } finally {
                db.close()
            }
        }

    private fun location(
        id: String,
        primary: Boolean,
    ) = Location(
        id = id,
        name = id,
        country = null,
        admin1 = null,
        latitude = 0.0,
        longitude = 0.0,
        timezone = "UTC",
        isPrimary = primary,
        sortOrder = 1,
    )
}
