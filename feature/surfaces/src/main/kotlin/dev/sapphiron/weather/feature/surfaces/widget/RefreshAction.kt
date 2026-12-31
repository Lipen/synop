package dev.sapphiron.weather.feature.surfaces.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import dev.sapphiron.weather.domain.repository.LocationsRepository
import dev.sapphiron.weather.domain.repository.WeatherRepository
import dev.sapphiron.weather.feature.surfaces.notification.NotificationUpdater
import kotlinx.coroutines.flow.first
import org.koin.core.context.GlobalContext

class RefreshAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val koin = GlobalContext.get()
        val locationId =
            koin
                .get<LocationsRepository>()
                .observePrimaryLocation()
                .first()
                ?.id ?: return
        koin.get<WeatherRepository>().refresh(locationId, force = true)
        WeatherWidget().updateAll(context)
        NotificationUpdater.update(context)
    }
}
