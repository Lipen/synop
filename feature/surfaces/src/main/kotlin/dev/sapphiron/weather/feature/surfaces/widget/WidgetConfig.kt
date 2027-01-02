package dev.sapphiron.weather.feature.surfaces.widget

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

internal val Context.widgetConfigsDataStore: DataStore<Preferences> by preferencesDataStore(name = "widget_configs")

data class WidgetConfig(
    val locationId: String? = null,
    val showFeels: Boolean = true,
    val showPrecip: Boolean = true,
)

internal object WidgetConfigStore {
    suspend fun load(
        context: Context,
        appWidgetId: Int,
    ): WidgetConfig {
        val prefs = context.widgetConfigsDataStore.data.first()
        return WidgetConfig(
            locationId = prefs[locationKey(appWidgetId)],
            showFeels = prefs[feelsKey(appWidgetId)] ?: true,
            showPrecip = prefs[precipKey(appWidgetId)] ?: true,
        )
    }

    suspend fun save(
        context: Context,
        appWidgetId: Int,
        config: WidgetConfig,
    ) {
        context.widgetConfigsDataStore.edit { prefs ->
            val locationId = config.locationId
            if (locationId != null) {
                prefs[locationKey(appWidgetId)] = locationId
            } else {
                prefs.remove(locationKey(appWidgetId))
            }
            prefs[feelsKey(appWidgetId)] = config.showFeels
            prefs[precipKey(appWidgetId)] = config.showPrecip
        }
    }

    suspend fun delete(
        context: Context,
        appWidgetIds: IntArray,
    ) {
        if (appWidgetIds.isEmpty()) return
        context.widgetConfigsDataStore.edit { prefs ->
            appWidgetIds.forEach { id ->
                prefs.remove(locationKey(id))
                prefs.remove(feelsKey(id))
                prefs.remove(precipKey(id))
            }
        }
    }

    private fun locationKey(appWidgetId: Int) = stringPreferencesKey("widget_${appWidgetId}_location")

    private fun feelsKey(appWidgetId: Int) = booleanPreferencesKey("widget_${appWidgetId}_feels")

    private fun precipKey(appWidgetId: Int) = booleanPreferencesKey("widget_${appWidgetId}_precip")
}
