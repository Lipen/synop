package dev.sapphiron.weather.feature.surfaces.widget

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.provider.AlarmClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.datastore.preferences.core.Preferences
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.sapphiron.weather.core.ui.AppLocale
import dev.sapphiron.weather.core.ui.WeatherFormat
import dev.sapphiron.weather.domain.model.DailyForecast
import dev.sapphiron.weather.domain.model.Location
import dev.sapphiron.weather.domain.model.WeatherCondition
import dev.sapphiron.weather.domain.model.WeatherSnapshot
import dev.sapphiron.weather.domain.repository.LocationsRepository
import dev.sapphiron.weather.domain.repository.WeatherRepository
import dev.sapphiron.weather.domain.settings.Settings
import dev.sapphiron.weather.domain.settings.SettingsRepository
import dev.sapphiron.weather.domain.settings.ThemeMode
import dev.sapphiron.weather.feature.surfaces.R
import dev.sapphiron.weather.feature.surfaces.weatherConditionIcon
import kotlinx.coroutines.flow.first
import org.koin.core.context.GlobalContext
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

private data class WidgetColors(
    val onSurface: Color,
    val secondary: Color,
    val primary: Color,
    val precipitation: Color,
)

private val LightWidgetColors =
    WidgetColors(
        onSurface = Color(0xFF1A1C22),
        secondary = Color(0xFF454B5C),
        primary = Color(0xFF3A4E8C),
        precipitation = Color(0xFF2E7FB8),
    )

private val DarkWidgetColors =
    WidgetColors(
        onSurface = Color(0xFFE2E4EC),
        secondary = Color(0xFFB4B9C8),
        primary = Color(0xFFB0C2F5),
        precipitation = Color(0xFF7CC4F2),
    )

class WeatherWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val koin = GlobalContext.get()
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val config = WidgetConfigStore.load(context, appWidgetId)
        val locationsRepository = koin.get<LocationsRepository>()
        val locations = locationsRepository.observeLocations().first()
        val primary = locations.firstOrNull { it.isPrimary } ?: locations.firstOrNull()
        val location = locations.firstOrNull { it.id == config.locationId } ?: primary
        val snapshot = location?.let { koin.get<WeatherRepository>().observeWeather(it.id).first() }
        val settings = koin.get<SettingsRepository>().settings.first()
        val now = koin.get<Clock>().instant()
        val localizedContext = AppLocale.localizedContext(context)
        val darkTheme =
            when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemNight(context)
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
        provideContent {
            val prefs = currentState<Preferences>()
            val refreshingAt = prefs[WIDGET_REFRESHING_AT]
            val refreshing =
                refreshingAt != null &&
                    now.toEpochMilli() - refreshingAt in 0..WIDGET_REFRESH_TIMEOUT_MILLIS
            WidgetContent(
                context = localizedContext,
                snapshot = snapshot,
                location = location,
                settings = settings,
                config = config,
                now = now,
                darkTheme = darkTheme,
                refreshing = refreshing,
            )
        }
    }

    override suspend fun onDelete(
        context: Context,
        glanceId: GlanceId,
    ) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        WidgetConfigStore.delete(context, intArrayOf(appWidgetId))
        super.onDelete(context, glanceId)
    }
}

@Composable
private fun WidgetContent(
    context: Context,
    snapshot: WeatherSnapshot?,
    location: Location?,
    settings: Settings,
    config: WidgetConfig,
    now: Instant,
    darkTheme: Boolean,
    refreshing: Boolean,
) {
    val colors = if (darkTheme) DarkWidgetColors else LightWidgetColors
    val size = LocalSize.current
    val format = widgetFormat(size.width.value)
    val dense = context.resources.configuration.fontScale >= 1.5f
    val rootModifier = GlanceModifier.fillMaxSize()
    val homeAction = actionStartActivity(widgetIntent(context, "weather://home"))
    val alarmAction = alarmAction(context)
    if (snapshot == null) {
        Column(
            modifier = rootModifier.clickable(homeAction).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WidgetText(
                text = context.getString(R.string.widget_no_data),
                color = colors.onSurface,
                fontSize = 13,
                maxLines = 3,
                textAlign = TextAlign.Center,
            )
        }
        return
    }
    val zone = runCatching { ZoneId.of(location?.timezone ?: "Europe/Moscow") }.getOrDefault(ZoneId.of("Europe/Moscow"))
    val today = now.atZone(zone).toLocalDate()
    val updatedAgo = WeatherFormat.updatedAgo(context, snapshot.fetchedAt, now)
    when (format) {
        WidgetFormat.COMPACT -> {
            CompactWidget(
                context = context,
                snapshot = snapshot,
                settings = settings,
                config = config,
                colors = colors,
                updatedAgo = updatedAgo,
                dense = dense,
                rootModifier = rootModifier,
                homeAction = homeAction,
                alarmAction = alarmAction,
            )
        }

        WidgetFormat.WIDE -> {
            WideWidget(
                context = context,
                snapshot = snapshot,
                location = location,
                settings = settings,
                config = config,
                colors = colors,
                today = today,
                zone = zone,
                updatedAgo = updatedAgo,
                dense = dense,
                refreshing = refreshing,
                rootModifier = rootModifier,
                homeAction = homeAction,
                alarmAction = alarmAction,
            )
        }
    }
}

@Composable
private fun CompactWidget(
    context: Context,
    snapshot: WeatherSnapshot,
    settings: Settings,
    config: WidgetConfig,
    colors: WidgetColors,
    updatedAgo: String,
    dense: Boolean,
    rootModifier: GlanceModifier,
    homeAction: Action,
    alarmAction: Action?,
) {
    val size = LocalSize.current
    val scale = (minOf(size.width.value, size.height.value) / 140f).coerceIn(1f, 1.35f)
    val tight = dense || size.height.value < 130f
    val current = snapshot.current
    val temperature = WeatherFormat.temperatureShort(context, current.temperatureC, settings.temperatureUnit)
    val condition = WeatherFormat.condition(context, current.condition)
    val feels = WeatherFormat.temperatureShort(context, current.feelsLikeC, settings.temperatureUnit)
    Column(
        modifier =
            rootModifier
                .semantics {
                    contentDescription =
                        listOfNotNull(
                            temperature,
                            condition,
                            if (config.showFeels &&
                                !tight
                            ) {
                                context.getString(R.string.notification_feels, feels)
                            } else {
                                null
                            },
                            updatedAgo,
                        ).joinToString(", ")
                }.padding((size.width.value * 0.045f).coerceIn(8f, 14f).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        WidgetClock(
            context = context,
            colors = colors,
            date = null,
            timeSizeSp = (24 * scale).roundToInt(),
            dateSizeSp = 10,
            alarmAction = alarmAction,
            modifier = GlanceModifier.width((90 * scale).dp),
        )
        Row(
            modifier =
                GlanceModifier
                    .padding(top = 2.dp)
                    .clickable(homeAction),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ConditionIcon(current.condition, current.isDay, colors.secondary, (26 * scale).roundToInt())
            Spacer(GlanceModifier.width((3 * scale).dp))
            WidgetText(temperature, colors.onSurface, (30 * scale).roundToInt(), FontWeight.Bold)
        }
        WidgetText(
            text = condition,
            color = colors.onSurface,
            fontSize = (12 * scale).roundToInt(),
            modifier = GlanceModifier.padding(top = 1.dp).clickable(homeAction),
            textAlign = TextAlign.Center,
        )
        if (config.showFeels && !tight) {
            WidgetText(
                text = context.getString(R.string.notification_feels, feels),
                color = colors.secondary,
                fontSize = (11 * scale).roundToInt(),
                modifier = GlanceModifier.padding(top = 1.dp).clickable(homeAction),
                textAlign = TextAlign.Center,
            )
        }
        WidgetText(
            text = updatedAgo,
            color = colors.secondary,
            fontSize = (10 * scale).roundToInt(),
            modifier = GlanceModifier.padding(top = 1.dp),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun WideWidget(
    context: Context,
    snapshot: WeatherSnapshot,
    location: Location?,
    settings: Settings,
    config: WidgetConfig,
    colors: WidgetColors,
    today: LocalDate,
    zone: ZoneId,
    updatedAgo: String,
    dense: Boolean,
    refreshing: Boolean,
    rootModifier: GlanceModifier,
    homeAction: Action,
    alarmAction: Action?,
) {
    val size = LocalSize.current
    val width = size.width.value
    val height = size.height.value
    val scale = minOf(width / 330f, height / 230f).coerceIn(0.9f, 1.5f)
    val padding = (width * 0.035f).coerceIn(10f, 16f).dp
    val current = snapshot.current
    val temperature = WeatherFormat.temperatureShort(context, current.temperatureC, settings.temperatureUnit)
    val condition = WeatherFormat.condition(context, current.condition)
    val feels = WeatherFormat.temperatureShort(context, current.feelsLikeC, settings.temperatureUnit)
    val place = location?.name?.takeIf { it.isNotBlank() }
    val detail =
        buildString {
            append(condition)
            if (config.showFeels && !dense) {
                append(" · ")
                append(context.getString(R.string.notification_feels, feels))
            }
        }
    val dayCount = (width / 70f).toInt().coerceIn(3, 5)
    val days = upcomingDays(snapshot, today, dayCount)
    val showPrecipLine = config.showPrecip && !dense && height >= 210f
    Column(
        modifier = rootModifier.padding(padding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WidgetClock(
                context = context,
                colors = colors,
                date = WeatherFormat.dateLabel(context, today),
                timeSizeSp = (50 * scale).roundToInt(),
                dateSizeSp = (15 * scale).roundToInt(),
                alarmAction = alarmAction,
                modifier = GlanceModifier.width((width * 0.33f).coerceIn(88f, 150f).dp),
            )
            Spacer(GlanceModifier.width((10 * scale).dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier =
                            GlanceModifier
                                .defaultWeight()
                                .clickable(homeAction),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ConditionIcon(current.condition, current.isDay, colors.secondary, (38 * scale).roundToInt())
                        Spacer(GlanceModifier.width((5 * scale).dp))
                        WidgetText(temperature, colors.onSurface, (50 * scale).roundToInt(), FontWeight.Bold)
                    }
                    RefreshControl(context = context, colors = colors, refreshing = refreshing)
                }
                WidgetText(
                    text = detail,
                    color = colors.onSurface,
                    fontSize = (16 * scale).roundToInt(),
                    fontWeight = FontWeight.Medium,
                    modifier =
                        GlanceModifier
                            .fillMaxWidth()
                            .padding(top = (2 * scale).dp)
                            .clickable(homeAction),
                )
                WidgetText(
                    text = listOfNotNull(place, updatedAgo).joinToString(" · "),
                    color = colors.secondary,
                    fontSize = (13 * scale).roundToInt(),
                    modifier =
                        GlanceModifier
                            .fillMaxWidth()
                            .padding(top = 1.dp)
                            .clickable(homeAction),
                )
            }
        }
        Row(
            modifier =
                GlanceModifier
                    .fillMaxWidth()
                    .padding(top = (8 * scale).dp),
        ) {
            days.forEach { day ->
                DayColumn(
                    modifier = GlanceModifier.defaultWeight(),
                    context = context,
                    day = day,
                    settings = settings,
                    colors = colors,
                    today = today,
                    zone = zone,
                    scale = scale,
                    showPrecip = showPrecipLine,
                )
            }
        }
    }
}

@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@Composable
private fun WidgetClock(
    context: Context,
    colors: WidgetColors,
    date: String?,
    timeSizeSp: Int,
    dateSizeSp: Int,
    alarmAction: Action?,
    modifier: GlanceModifier = GlanceModifier,
) {
    val remoteViews =
        RemoteViews(context.packageName, R.layout.widget_clock).apply {
            setTextViewTextSize(R.id.widget_clock_time, TypedValue.COMPLEX_UNIT_SP, timeSizeSp.toFloat())
            setTextViewTextSize(R.id.widget_clock_date, TypedValue.COMPLEX_UNIT_SP, dateSizeSp.toFloat())
            setTextColor(R.id.widget_clock_time, colors.onSurface.toArgb())
            setTextColor(R.id.widget_clock_date, colors.secondary.toArgb())
            if (date != null) {
                setTextViewText(R.id.widget_clock_date, date)
            } else {
                setViewVisibility(R.id.widget_clock_date, View.GONE)
            }
        }
    AndroidRemoteViews(
        remoteViews = remoteViews,
        modifier = if (alarmAction != null) modifier.clickable(alarmAction) else modifier,
    )
}

@Composable
private fun DayColumn(
    modifier: GlanceModifier,
    context: Context,
    day: DailyForecast,
    settings: Settings,
    colors: WidgetColors,
    today: LocalDate,
    zone: ZoneId,
    scale: Float,
    showPrecip: Boolean,
) {
    val range = WeatherFormat.temperatureRange(context, day.tempMinC, day.tempMaxC, settings.temperatureUnit)
    val precip =
        if (!showPrecip) {
            null
        } else {
            val probability = day.precipProbabilityMax?.takeIf { it > 0 }
            val amount = day.precipSumMm
            when {
                probability != null -> {
                    val total = WeatherFormat.precipitation(context, amount, settings.precipUnit)
                    "$probability% · $total"
                }

                amount > 0 -> {
                    WeatherFormat.precipitation(context, amount, settings.precipUnit)
                }

                else -> {
                    null
                }
            }
        }
    Column(
        modifier =
            modifier
                .clickable(actionStartActivity(widgetIntent(context, "weather://day?date=${day.date}")))
                .semantics { contentDescription = listOfNotNull(range, precip).joinToString(", ") },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        WidgetText(
            text = WeatherFormat.dayLabel(context, day.date, today, zone),
            color = colors.onSurface,
            fontSize = (16 * scale).roundToInt(),
            textAlign = TextAlign.Center,
        )
        WidgetText(
            text = range,
            color = colors.onSurface,
            fontSize = (18 * scale).roundToInt(),
            fontWeight = FontWeight.Medium,
            modifier = GlanceModifier.padding(top = 1.dp),
            textAlign = TextAlign.Center,
        )
        if (precip != null) {
            WidgetText(
                text = precip,
                color = colors.precipitation,
                fontSize = (13 * scale).roundToInt(),
                modifier = GlanceModifier.padding(top = 1.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun RefreshControl(
    context: Context,
    colors: WidgetColors,
    refreshing: Boolean,
) {
    Box(
        modifier =
            GlanceModifier
                .size(48.dp)
                .semantics {
                    contentDescription =
                        context.getString(if (refreshing) R.string.widget_refreshing else R.string.widget_refresh)
                }.clickable(actionRunCallback<RefreshAction>()),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_refresh),
            contentDescription = null,
            modifier = GlanceModifier.size(20.dp),
            colorFilter = ColorFilter.tint(ColorProvider(if (refreshing) colors.secondary else colors.primary)),
        )
    }
}

@Composable
private fun ConditionIcon(
    condition: WeatherCondition,
    isDay: Boolean,
    color: Color,
    sizeDp: Int,
) {
    Image(
        provider = ImageProvider(weatherConditionIcon(condition, isDay)),
        contentDescription = null,
        modifier = GlanceModifier.size(sizeDp.dp),
        colorFilter = ColorFilter.tint(ColorProvider(color)),
    )
}

@Composable
private fun WidgetText(
    text: String,
    color: Color,
    fontSize: Int,
    fontWeight: FontWeight = FontWeight.Normal,
    modifier: GlanceModifier = GlanceModifier,
    maxLines: Int = 1,
    textAlign: TextAlign? = null,
) {
    Text(
        text = text,
        modifier = modifier,
        style =
            TextStyle(
                color = ColorProvider(color),
                fontSize = fontSize.sp,
                fontWeight = fontWeight,
                textAlign = textAlign,
            ),
        maxLines = maxLines,
    )
}

private fun widgetIntent(
    context: Context,
    uri: String,
): Intent =
    Intent()
        .setComponent(ComponentName(context.packageName, "dev.sapphiron.weather.MainActivity"))
        .setData(uri.toUri())
        .addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP,
        )

private fun alarmAction(context: Context): Action? {
    val resolver = context.packageManager
    val show = Intent(AlarmClock.ACTION_SHOW_ALARMS)
    val set = Intent(AlarmClock.ACTION_SET_ALARM)
    val showComponent = show.resolveActivity(resolver)
    val component =
        showComponent
            ?: set.resolveActivity(resolver)
            ?: return null
    val intent = if (showComponent != null) show else set
    val explicit =
        Intent(intent)
            .setComponent(component)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
    return actionStartActivity(explicit)
}

private fun isSystemNight(context: Context): Boolean =
    (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES

class WeatherWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeatherWidget()
}
