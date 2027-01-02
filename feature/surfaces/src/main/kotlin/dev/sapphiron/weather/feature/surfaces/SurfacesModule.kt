package dev.sapphiron.weather.feature.surfaces

import android.content.Context
import androidx.glance.appwidget.updateAll
import dev.sapphiron.weather.domain.surfaces.SurfaceUpdater
import dev.sapphiron.weather.feature.surfaces.notification.NotificationUpdater
import dev.sapphiron.weather.feature.surfaces.notification.UpdateNotifier
import dev.sapphiron.weather.feature.surfaces.widget.WeatherWidget
import dev.sapphiron.weather.feature.surfaces.work.WeatherWorkScheduler
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

class AndroidSurfaceUpdater(
    private val context: Context,
) : SurfaceUpdater {
    override suspend fun updateAll() {
        NotificationUpdater.update(context)
        if (!context.packageName.endsWith(".debug")) {
            UpdateNotifier.createChannel(context)
        }
        WeatherWidget().updateAll(context)
    }

    override suspend fun rescheduleRefresh(intervalMinutes: Int) {
        WeatherWorkScheduler.schedule(context, intervalMinutes)
    }
}

val surfacesModule =
    module {
        single<SurfaceUpdater> { AndroidSurfaceUpdater(androidContext()) }
    }
