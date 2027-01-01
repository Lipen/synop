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
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.sapphiron.weather.core.ui.AppLocale
import dev.sapphiron.weather.core.ui.WeatherFormat
import dev.sapphiron.weather.domain.model.WeatherCondition
import dev.sapphiron.weather.domain.repository.WeatherRepository
import dev.sapphiron.weather.domain.settings.SettingsRepository
import dev.sapphiron.weather.feature.surfaces.R
import kotlinx.coroutines.flow.first
import org.koin.core.context.GlobalContext
import java.time.temporal.ChronoUnit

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
        val current = snapshot.current
        val condition = WeatherFormat.condition(localizedContext, current.condition)
        val temperature =
            WeatherFormat.temperatureShort(
                localizedContext,
                current.temperatureC,
                settings.temperatureUnit,
                signed = true,
            )
        val title = "$temperature · $condition"
        val hour = current.time.truncatedTo(ChronoUnit.HOURS)
        val currentHour =
            snapshot.hourly.firstOrNull { it.time == hour }
                ?: snapshot.hourly.firstOrNull { !it.time.isBefore(hour) }
        val feelsLike =
            localizedContext.getString(
                R.string.notification_feels,
                WeatherFormat.temperature(localizedContext, current.feelsLikeC, settings.temperatureUnit),
            )
        val wind =
            localizedContext.getString(
                R.string.notification_wind,
                WeatherFormat.wind(localizedContext, current.windMs, settings.windUnit),
            )
        val precipitationValue =
            buildString {
                append(WeatherFormat.precipitation(localizedContext, current.precipitationMm, settings.precipUnit))
                currentHour?.precipProbabilityPercent?.takeIf { it > 0 }?.let { probability ->
                    append(" · ")
                    append(probability)
                    append('%')
                }
            }
        val precipitation =
            localizedContext.getString(R.string.notification_precip, precipitationValue)
        val summary = listOf(feelsLike, wind, precipitation).joinToString(" · ")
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
        val icon = notificationIcon(current.condition, current.isDay)
        val views =
            RemoteViews(localizedContext.packageName, R.layout.notification_weather).apply {
                setImageViewResource(R.id.notification_icon, icon)
                setTextViewText(R.id.notification_temperature, temperature)
                setTextViewText(R.id.notification_feels, feelsLike)
                setTextViewText(R.id.notification_wind, wind)
                setTextViewText(R.id.notification_precip, precipitation)
                setOnClickPendingIntent(R.id.notification_root, pendingIntent)
            }
        val notification =
            NotificationCompat
                .Builder(localizedContext, CHANNEL_ID)
                .setSmallIcon(icon)
                .setContentTitle(title)
                .setContentText(summary)
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(views)
                .setCustomBigContentView(views)
                .setContentIntent(pendingIntent)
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

    private fun notificationIcon(
        condition: WeatherCondition,
        isDay: Boolean,
    ): Int =
        when (condition) {
            WeatherCondition.CLEAR, WeatherCondition.MAINLY_CLEAR -> {
                if (isDay) R.drawable.ic_stat_clear else R.drawable.ic_stat_night
            }

            WeatherCondition.PARTLY_CLOUDY -> {
                if (isDay) R.drawable.ic_stat_weather else R.drawable.ic_stat_night
            }

            WeatherCondition.DRIZZLE, WeatherCondition.FREEZING_DRIZZLE,
            WeatherCondition.RAIN, WeatherCondition.FREEZING_RAIN,
            WeatherCondition.RAIN_SHOWERS,
            -> {
                R.drawable.ic_stat_rain
            }

            WeatherCondition.SNOW, WeatherCondition.SNOW_SHOWERS -> {
                R.drawable.ic_stat_snow
            }

            WeatherCondition.THUNDERSTORM -> {
                R.drawable.ic_stat_thunder
            }

            WeatherCondition.OVERCAST, WeatherCondition.FOG, WeatherCondition.UNKNOWN -> {
                R.drawable.ic_stat_weather
            }
        }

    private fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
}
