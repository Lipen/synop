package dev.sapphiron.weather.feature.surfaces.widget

import android.content.Context
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import dev.sapphiron.weather.domain.repository.LocationsRepository
import kotlinx.coroutines.flow.first
import org.koin.core.context.GlobalContext
import java.time.Clock

internal val WIDGET_REFRESHING_AT = longPreferencesKey("refreshing_at")

internal const val WIDGET_REFRESH_TIMEOUT_MILLIS = 30_000L

class RefreshAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val koin = GlobalContext.get()
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        val config = WidgetConfigStore.load(context, appWidgetId)
        val locations = koin.get<LocationsRepository>().observeLocations().first()
        val locationId =
            locations.firstOrNull { it.id == config.locationId }?.id
                ?: (locations.firstOrNull { it.isPrimary } ?: locations.firstOrNull())?.id
                ?: return
        val clock = koin.get<Clock>()
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs[WIDGET_REFRESHING_AT] = clock.millis()
        }
        WeatherWidget().update(context, glanceId)
        WidgetRefreshWorker.enqueue(context, locationId)
    }
}
