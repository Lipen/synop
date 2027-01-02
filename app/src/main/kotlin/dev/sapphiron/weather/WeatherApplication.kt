package dev.sapphiron.weather

import android.app.Application
import dev.sapphiron.weather.core.data.di.dataModule
import dev.sapphiron.weather.core.ui.AppLocale
import dev.sapphiron.weather.domain.settings.SettingsRepository
import dev.sapphiron.weather.feature.locations.locationsModule
import dev.sapphiron.weather.feature.settings.settingsModule
import dev.sapphiron.weather.feature.surfaces.notification.NotificationUpdater
import dev.sapphiron.weather.feature.surfaces.surfacesModule
import dev.sapphiron.weather.feature.surfaces.work.UpdateWorkScheduler
import dev.sapphiron.weather.feature.surfaces.work.WeatherWorkScheduler
import dev.sapphiron.weather.feature.weather.weatherModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

class WeatherApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        AppLocale.init(this)
        startKoin {
            androidContext(this@WeatherApplication)
            modules(
                appModule,
                dataModule,
                weatherModule,
                locationsModule,
                settingsModule,
                surfacesModule,
            )
        }
        applicationScope.launch {
            runCatching { NotificationUpdater.update(this@WeatherApplication) }
            val interval =
                runCatching {
                    GlobalContext
                        .get()
                        .get<SettingsRepository>()
                        .settings
                        .first()
                        .refreshIntervalMinutes
                }.getOrDefault(DEFAULT_REFRESH_MINUTES)
            try {
                WeatherWorkScheduler.schedule(this@WeatherApplication, interval)
            } catch (e: Exception) {
                // WorkManager is normally ready here; ignore scheduling failure and retry on next launch.
            }
            if (!packageName.endsWith(".debug")) {
                runCatching { UpdateWorkScheduler.schedule(this@WeatherApplication) }
            }
        }
    }

    private companion object {
        const val DEFAULT_REFRESH_MINUTES = 30
    }
}
