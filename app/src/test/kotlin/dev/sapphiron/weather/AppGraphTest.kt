package dev.sapphiron.weather

import dev.sapphiron.weather.core.data.db.AppDatabase
import dev.sapphiron.weather.core.data.di.dataModule
import dev.sapphiron.weather.domain.provider.GeocodingProvider
import dev.sapphiron.weather.domain.provider.WeatherProvider
import dev.sapphiron.weather.domain.repository.LocationsRepository
import dev.sapphiron.weather.domain.repository.WeatherRepository
import dev.sapphiron.weather.domain.settings.SettingsRepository
import dev.sapphiron.weather.domain.surfaces.SurfaceUpdater
import dev.sapphiron.weather.feature.locations.locationsModule
import dev.sapphiron.weather.feature.settings.settingsModule
import dev.sapphiron.weather.feature.surfaces.surfacesModule
import dev.sapphiron.weather.feature.weather.weatherModule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class AppGraphTest {
    @Test
    fun koinGraphResolvesAndSeedsSaintPetersburg() =
        runBlocking {
            val context = RuntimeEnvironment.getApplication()
            val koinApplication =
                startKoin {
                    androidContext(context)
                    modules(
                        dataModule,
                        weatherModule,
                        locationsModule,
                        settingsModule,
                        surfacesModule,
                    )
                }
            try {
                val koin = koinApplication.koin
                assertNotNull(koin.get<WeatherRepository>())
                assertNotNull(koin.get<LocationsRepository>())
                assertNotNull(koin.get<SettingsRepository>())
                assertNotNull(koin.get<WeatherProvider>())
                assertNotNull(koin.get<GeocodingProvider>())
                assertNotNull(koin.get<SurfaceUpdater>())

                val primary = koin.get<LocationsRepository>().observePrimaryLocation().first()
                assertNotNull(primary)
                assertEquals("Санкт-Петербург", primary?.name)
                assertEquals("Europe/Moscow", primary?.timezone)
            } finally {
                val database: AppDatabase = koinApplication.koin.get()
                database.close()
                stopKoin()
            }
        }
}
