package dev.sapphiron.weather.feature.surfaces.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.os.Build
import android.text.Html
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.IconCompat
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
        val wind = WeatherFormat.wind(localizedContext, current.windMs, settings.windUnit)
        val precipitation =
            buildString {
                append(WeatherFormat.precipitation(localizedContext, current.precipitationMm, settings.precipUnit))
                currentHour?.precipProbabilityPercent?.takeIf { it > 0 }?.let { probability ->
                    append(" · ")
                    append(probability)
                    append('%')
                }
            }
        val feelsLikeValue =
            WeatherFormat.temperature(localizedContext, current.feelsLikeC, settings.temperatureUnit)
        val feelsLike = localizedContext.getString(R.string.notification_feels, feelsLikeValue)
        val summary = listOf(feelsLike, wind, precipitation).joinToString(" · ")
        val windWithDirection =
            listOf(
                wind,
                WeatherFormat.windDirection(localizedContext, current.windDirDeg),
            ).joinToString(", ")
        val gusts = WeatherFormat.wind(localizedContext, current.windGustMs, settings.windUnit)
        val pressure = WeatherFormat.pressure(localizedContext, current.pressureHpa, settings.pressureUnit)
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
        val expandedViews =
            RemoteViews(localizedContext.packageName, R.layout.notification_weather_expanded).apply {
                setImageViewResource(R.id.notification_expanded_icon, icon)
                setTextViewText(R.id.notification_expanded_temperature, temperature)
                setTextViewText(R.id.notification_expanded_condition, condition)
                setTextViewText(
                    R.id.notification_expanded_feels,
                    detailText(localizedContext, R.string.notification_detail_feels, feelsLikeValue),
                )
                setTextViewText(
                    R.id.notification_expanded_wind,
                    detailText(localizedContext, R.string.notification_detail_wind, windWithDirection),
                )
                setTextViewText(
                    R.id.notification_expanded_gusts,
                    detailText(localizedContext, R.string.notification_detail_gusts, gusts),
                )
                setTextViewText(
                    R.id.notification_expanded_pressure,
                    detailText(localizedContext, R.string.notification_detail_pressure, pressure),
                )
                setTextViewText(
                    R.id.notification_expanded_humidity,
                    detailText(localizedContext, R.string.notification_detail_humidity, "${current.humidityPercent}%"),
                )
                setTextViewText(
                    R.id.notification_expanded_precip,
                    detailText(localizedContext, R.string.notification_detail_precip, precipitation),
                )
                setOnClickPendingIntent(R.id.notification_expanded_root, pendingIntent)
            }
        val notification =
            NotificationCompat
                .Builder(localizedContext, CHANNEL_ID)
                .setSmallIcon(temperatureSmallIcon(temperature))
                .setContentTitle(title)
                .setContentText(summary)
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(views)
                .setCustomBigContentView(expandedViews)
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

    private fun detailText(
        context: Context,
        stringRes: Int,
        value: String,
    ): CharSequence = Html.fromHtml(context.getString(stringRes, value), Html.FROM_HTML_MODE_LEGACY)

    private fun temperatureSmallIcon(temperature: String): IconCompat {
        val number = temperature.removePrefix("+").removeSuffix("°")
        val degree = "°"
        val size = 96
        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)
        val paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        val degreeScale = 0.45f
        val gap = size * 0.015f
        val numberBounds = Rect()
        val degreeBounds = Rect()
        var numberSize = size * 1.25f
        paint.textSize = numberSize
        paint.getTextBounds(number, 0, number.length, numberBounds)
        paint.textSize = numberSize * degreeScale
        paint.getTextBounds(degree, 0, degree.length, degreeBounds)
        val totalWidth = numberBounds.width() + gap + degreeBounds.width()
        val scale =
            minOf(
                1f,
                size * 0.94f / totalWidth.coerceAtLeast(1f),
                size * 0.88f / numberBounds.height().coerceAtLeast(1),
            )
        numberSize *= scale
        paint.textSize = numberSize
        paint.getTextBounds(number, 0, number.length, numberBounds)
        val numberWidth = numberBounds.width().toFloat()
        val numberHeight = numberBounds.height().toFloat()
        paint.textSize = numberSize * degreeScale
        paint.getTextBounds(degree, 0, degree.length, degreeBounds)
        val degreeWidth = degreeBounds.width().toFloat()
        val startX = (size - (numberWidth + gap + degreeWidth)) / 2f
        val numberTop = (size - numberHeight) / 2f
        paint.textSize = numberSize
        canvas.drawText(number, startX - numberBounds.left, numberTop - numberBounds.top, paint)
        paint.textSize = numberSize * degreeScale
        canvas.drawText(
            degree,
            startX + numberWidth + gap - degreeBounds.left,
            numberTop - degreeBounds.top,
            paint,
        )
        return IconCompat.createWithBitmap(bitmap)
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
