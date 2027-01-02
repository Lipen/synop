package dev.sapphiron.weather.feature.surfaces.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.sapphiron.weather.core.ui.appVersion
import dev.sapphiron.weather.domain.update.UpdateRepository
import dev.sapphiron.weather.feature.surfaces.notification.UpdateNotifier
import org.koin.core.context.GlobalContext
import java.util.concurrent.TimeUnit

class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        if (applicationContext.packageName.endsWith(".debug")) return Result.success()
        val repository = GlobalContext.get().get<UpdateRepository>()
        return repository.checkForUpdate(appVersion(applicationContext), force = true).fold(
            onSuccess = { update ->
                if (update == null) {
                    UpdateNotifier.cancel(applicationContext)
                } else {
                    UpdateNotifier.notifyUpdate(applicationContext, update)
                }
                Result.success()
            },
            onFailure = {
                if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.success()
            },
        )
    }

    private companion object {
        const val MAX_RETRIES = 1
    }
}

object UpdateWorkScheduler {
    const val WORK_NAME = "update-daily-check"

    fun schedule(context: Context) {
        val request =
            PeriodicWorkRequestBuilder<UpdateCheckWorker>(24L, TimeUnit.HOURS)
                .setInitialDelay(24L, TimeUnit.HOURS)
                .setConstraints(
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
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }
}
