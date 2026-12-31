package dev.sapphiron.weather.core.data.repository

import dev.sapphiron.weather.core.data.FakeClock
import dev.sapphiron.weather.core.data.FakeWeatherProvider
import dev.sapphiron.weather.core.data.db.buildDatabase
import dev.sapphiron.weather.core.data.sampleSnapshot
import dev.sapphiron.weather.domain.model.WeatherSnapshot
import dev.sapphiron.weather.domain.provider.WeatherProviderException
import dev.sapphiron.weather.domain.repository.DataError
import dev.sapphiron.weather.domain.repository.RefreshResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.Duration
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RefreshOrchestratorTest {
    private val context = RuntimeEnvironment.getApplication()
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    private val clock = FakeClock(Instant.parse("2027-01-01T01:00:00Z"))

    @Test
    fun seedsSaintPetersburgAsPrimaryLocation() =
        runTest {
            val db = buildDatabase(context, null)
            try {
                val primary = db.locationDao().getPrimaryLocation()
                assertNotNull(primary)
                assertEquals("Санкт-Петербург", primary!!.name)
                assertEquals("Europe/Moscow", primary.timezone)
                assertEquals(59.9386, primary.latitude, 0.0001)
                assertEquals(30.3141, primary.longitude, 0.0001)
            } finally {
                db.close()
            }
        }

    @Test
    fun refreshStoresSnapshotAndSkipsWithinMinute() =
        runTest {
            val db = buildDatabase(context, null)
            try {
                val provider = FakeWeatherProvider(Result.success(sampleSnapshot()))
                val orchestrator =
                    RefreshOrchestrator(
                        weatherDao = db.weatherDao(),
                        locationDao = db.locationDao(),
                        provider = provider,
                        json = json,
                        clock = clock,
                        ioDispatcher = Dispatchers.Unconfined,
                    )

                val first = orchestrator.refresh("default-spb", force = false)
                assertTrue(first is RefreshResult.Success)
                assertEquals(1, provider.calls)

                val stored = db.weatherDao().getSnapshot("default-spb")
                assertNotNull(stored)
                val decoded = json.decodeFromString(WeatherSnapshot.serializer(), stored!!.payload)
                assertEquals(clock.instant(), decoded.fetchedAt)
                assertEquals(4.1, decoded.current.temperatureC, 0.0001)

                clock.advance(Duration.ofSeconds(30))
                val skipped = orchestrator.refresh("default-spb", force = false)
                assertEquals(RefreshResult.Skipped, skipped)
                assertEquals(1, provider.calls)

                clock.advance(Duration.ofSeconds(31))
                val second = orchestrator.refresh("default-spb", force = false)
                assertTrue(second is RefreshResult.Success)
                assertEquals(2, provider.calls)

                val updatedFetchedAt = clock.instant()
                provider.result = Result.failure(WeatherProviderException(DataError.Network))
                val failed = orchestrator.refresh("default-spb", force = true)
                assertEquals(RefreshResult.Failure(DataError.Network), failed)
                assertEquals(3, provider.calls)
                val kept = db.weatherDao().getSnapshot("default-spb")
                assertNotNull(kept)
                assertEquals(updatedFetchedAt.toEpochMilli(), kept!!.fetchedAt)
            } finally {
                db.close()
            }
        }

    @Test
    fun refreshReturnsNoLocationForUnknownId() =
        runTest {
            val db = buildDatabase(context, null)
            try {
                val provider = FakeWeatherProvider(Result.success(sampleSnapshot()))
                val orchestrator =
                    RefreshOrchestrator(
                        weatherDao = db.weatherDao(),
                        locationDao = db.locationDao(),
                        provider = provider,
                        json = json,
                        clock = clock,
                        ioDispatcher = Dispatchers.Unconfined,
                    )

                val result = orchestrator.refresh("missing", force = true)

                assertEquals(RefreshResult.Failure(DataError.NoLocation), result)
                assertEquals(0, provider.calls)
            } finally {
                db.close()
            }
        }
}
