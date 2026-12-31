package dev.sapphiron.weather.feature.surfaces.work

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.sapphiron.weather.domain.repository.LocationsRepository
import dev.sapphiron.weather.domain.repository.RefreshResult
import dev.sapphiron.weather.domain.repository.WeatherRepository
import dev.sapphiron.weather.feature.surfaces.notification.NotificationUpdater
import dev.sapphiron.weather.feature.surfaces.widget.WeatherWidget
import kotlinx.coroutines.flow.first
import org.koin.core.context.GlobalContext
import java.util.concurrent.TimeUnit

class WeatherRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val koin = GlobalContext.get()
        val locationId =
            koin
                .get<LocationsRepository>()
                .observePrimaryLocation()
                .first()
                ?.id
                ?: return Result.success()
        return when (koin.get<WeatherRepository>().refresh(locationId, force = false)) {
            is RefreshResult.Success -> {
                WeatherWidget().updateAll(applicationContext)
                NotificationUpdater.update(applicationContext)
                Result.success()
            }

            is RefreshResult.Failure -> {
                if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.success()
            }

            RefreshResult.Skipped -> {
                Result.success()
            }
        }
    }

    private companion object {
        const val MAX_RETRIES = 2
    }
}

object WeatherWorkScheduler {
    const val WORK_NAME = "weather-periodic-refresh"

    fun schedule(
        context: Context,
        intervalMinutes: Int,
    ) {
        val request =
            PeriodicWorkRequestBuilder<WeatherRefreshWorker>(
                intervalMinutes.toLong().coerceAtLeast(15L),
                TimeUnit.MINUTES,
            ).setConstraints(
                Constraints
                    .Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            ).setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                30L,
                TimeUnit.SECONDS,
            ).build()
        WorkManager
            .getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}
