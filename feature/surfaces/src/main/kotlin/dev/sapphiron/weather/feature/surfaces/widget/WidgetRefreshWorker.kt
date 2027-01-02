package dev.sapphiron.weather.feature.surfaces.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dev.sapphiron.weather.domain.repository.RefreshResult
import dev.sapphiron.weather.domain.repository.WeatherRepository
import dev.sapphiron.weather.feature.surfaces.notification.NotificationUpdater
import org.koin.core.context.GlobalContext
import java.util.concurrent.TimeUnit

class WidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val locationId = inputData.getString(KEY_LOCATION_ID) ?: return Result.success()
        val koin = GlobalContext.get()
        val result = koin.get<WeatherRepository>().refresh(locationId, force = true)
        val manager = GlanceAppWidgetManager(applicationContext)
        manager.getGlanceIds(WeatherWidget::class.java).forEach { glanceId ->
            updateAppWidgetState(applicationContext, glanceId) { prefs ->
                prefs.remove(WIDGET_REFRESHING_AT)
            }
        }
        WeatherWidget().updateAll(applicationContext)
        NotificationUpdater.update(applicationContext)
        return if (result is RefreshResult.Failure && runAttemptCount < 2) {
            Result.retry()
        } else {
            Result.success()
        }
    }

    companion object {
        private const val KEY_LOCATION_ID = "location_id"

        fun enqueue(
            context: Context,
            locationId: String,
        ) {
            val request =
                OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
                    .setInputData(workDataOf(KEY_LOCATION_ID to locationId))
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15L, TimeUnit.SECONDS)
                    .build()
            WorkManager
                .getInstance(context)
                .enqueueUniqueWork("widget-refresh-$locationId", ExistingWorkPolicy.KEEP, request)
        }
    }
}
