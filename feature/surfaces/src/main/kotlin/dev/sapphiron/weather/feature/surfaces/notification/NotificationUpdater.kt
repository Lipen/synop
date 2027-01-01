package dev.sapphiron.weather.feature.surfaces.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.sapphiron.weather.core.ui.AppLocale
import dev.sapphiron.weather.core.ui.WeatherFormat
import dev.sapphiron.weather.domain.repository.LocationsRepository
import dev.sapphiron.weather.domain.repository.WeatherRepository
import dev.sapphiron.weather.domain.settings.SettingsRepository
import dev.sapphiron.weather.feature.surfaces.R
import kotlinx.coroutines.flow.first
import org.koin.core.context.GlobalContext
import java.time.ZoneId

object NotificationUpdater {
    const val CHANNEL_ID = "weather_ongoing"
    const val NOTIFICATION_ID = 1001

    @SuppressLint("MissingPermission")
    suspend fun update(context: Context) {
        val localizedContext = AppLocale.localizedContext(context)
        val manager = NotificationManagerCompat.from(context)
        val koin = GlobalContext.get()
        val settings = koin.get<SettingsRepository>().settings.first()
        if (!settings.notificationsEnabled || !hasPermission(context)) {
            manager.cancel(NOTIFICATION_ID)
            return
        }
        val snapshot = koin.get<WeatherRepository>().observePrimaryWeather().first()
        if (snapshot == null) {
            manager.cancel(NOTIFICATION_ID)
            return
        }
        val location = koin.get<LocationsRepository>().observePrimaryLocation().first()
        val zone =
            runCatching { ZoneId.of(location?.timezone ?: "Europe/Moscow") }
                .getOrDefault(ZoneId.of("Europe/Moscow"))
        val current = snapshot.current
        val title =
            "${WeatherFormat.temperatureShort(
                localizedContext,
                current.temperatureC,
                settings.temperatureUnit,
            )} · ${WeatherFormat.condition(localizedContext, current.condition)}"
        val body =
            localizedContext.getString(
                R.string.notification_feels,
                WeatherFormat.temperatureShort(localizedContext, current.feelsLikeC, settings.temperatureUnit),
            ) + " · " + WeatherFormat.updatedAt(localizedContext, snapshot.fetchedAt, zone)
        ensureChannel(localizedContext)
        val launchIntent =
            context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            } ?: return
        val pendingIntent =
            PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val notification =
            NotificationCompat
                .Builder(localizedContext, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_weather)
                .setContentTitle(title)
                .setContentText(body)
                .setContentIntent(pendingIntent)
                .addAction(0, localizedContext.getString(R.string.notification_open), pendingIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setShowWhen(false)
                .build()
        try {
            manager.notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            manager.cancel(NOTIFICATION_ID)
        }
    }

    fun createChannel(context: Context) {
        ensureChannel(AppLocale.localizedContext(context))
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = context.getString(R.string.notification_channel_description)
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
        manager.createNotificationChannel(channel)
    }

    private fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
}
