package dev.sapphiron.weather.feature.surfaces.widget

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.os.Build
import android.provider.AlarmClock
import android.util.TypedValue
import android.view.Gravity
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
        secondary = Color(0xFFC1C6D3),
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
        val localizedContext = AppLocale.localizedContext(context)
        val darkTheme =
            when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemNight(context)
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
        provideContent {
            val now = koin.get<Clock>().instant()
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
    val format = widgetFormat(size.width.value, size.height.value)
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
        WidgetFormat.ROW -> {
            RowWidget(
                context = context,
                snapshot = snapshot,
                settings = settings,
                colors = colors,
                rootModifier = rootModifier,
                homeAction = homeAction,
                alarmAction = alarmAction,
                refreshing = refreshing,
            )
        }

        WidgetFormat.COMPACT -> {
            CompactWidget(
                context = context,
                snapshot = snapshot,
                settings = settings,
                config = config,
                colors = colors,
                today = today,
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
                now = now,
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
private fun RowWidget(
    context: Context,
    snapshot: WeatherSnapshot,
    settings: Settings,
    colors: WidgetColors,
    rootModifier: GlanceModifier,
    homeAction: Action,
    alarmAction: Action?,
    refreshing: Boolean,
) {
    val size = LocalSize.current
    val width = size.width.value
    val height = size.height.value
    val narrow = width < 280f
    val scale = minOf(width / 170f, height / 75f).coerceIn(0.7f, 1.35f)
    val current = snapshot.current
    val temperature =
        WeatherFormat.temperatureShort(
            context,
            current.temperatureC,
            settings.temperatureUnit,
            signed = true,
        )
    val condition = WeatherFormat.condition(context, current.condition)
    val timeSize =
        if (narrow) {
            minOf(26f * scale, (width - 90f) / 3.2f).coerceIn(14f, 28f).roundToInt()
        } else {
            (34f * scale).coerceIn(20f, 42f).roundToInt()
        }
    val clockWidth = (timeSize * 3.2f).coerceAtMost(width * 0.48f)
    val tempSize = (if (narrow) 24f else 32f * scale).coerceIn(20f, 42f).roundToInt()
    val showCondition = !narrow && width >= 350f
    val showRefresh = width >= 350f
    Row(
        modifier =
            rootModifier
                .padding(horizontal = (width * 0.03f).coerceIn(8f, 12f).dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WidgetClock(
            context = context,
            colors = colors,
            date = null,
            timeSizeSp = timeSize,
            dateSizeSp = 10,
            maxWidthDp = clockWidth,
            alarmAction = alarmAction,
        )
        Spacer(GlanceModifier.defaultWeight())
        Row(
            modifier = GlanceModifier.clickable(homeAction),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ConditionIcon(
                condition = current.condition,
                isDay = current.isDay,
                color = colors.secondary,
                sizeDp = (26 * scale).roundToInt().coerceAtLeast(18),
            )
            Spacer(GlanceModifier.width((3 * scale).dp))
            WidgetText(temperature, colors.onSurface, tempSize, FontWeight.Bold)
            if (showCondition) {
                Spacer(GlanceModifier.width((5 * scale).dp))
                WidgetText(condition, colors.onSurface, (13 * scale).roundToInt().coerceAtLeast(12))
            }
        }
        if (showRefresh) {
            RefreshControl(context = context, colors = colors, refreshing = refreshing)
        } else {
            Spacer(GlanceModifier.width((4 * scale).dp))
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
    today: LocalDate,
    updatedAgo: String,
    dense: Boolean,
    rootModifier: GlanceModifier,
    homeAction: Action,
    alarmAction: Action?,
) {
    val size = LocalSize.current
    val width = size.width.value
    val height = size.height.value
    val scale = (minOf(width, height) / 140f).coerceIn(1f, 1.45f)
    val tight = dense || height < 130f
    val current = snapshot.current
    val temperature =
        WeatherFormat.temperatureShort(
            context,
            current.temperatureC,
            settings.temperatureUnit,
            signed = true,
        )
    val condition = WeatherFormat.condition(context, current.condition)
    val feels = WeatherFormat.temperatureShort(context, current.feelsLikeC, settings.temperatureUnit, signed = true)
    val todayRange =
        upcomingDays(snapshot, today, 1)
            .firstOrNull()
            ?.let {
                val range =
                    WeatherFormat.temperatureRange(
                        context,
                        it.tempMinC,
                        it.tempMaxC,
                        settings.temperatureUnit,
                        signed = true,
                    )
                if (config.showPrecip) {
                    val probability = it.precipProbabilityMax?.takeIf { p -> p > 0 }
                    if (probability != null) "$range · $probability%" else range
                } else {
                    range
                }
            }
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
                }.padding((width * 0.045f).coerceIn(8f, 14f).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        WidgetClock(
            context = context,
            colors = colors,
            date = null,
            timeSizeSp = (30 * scale).roundToInt(),
            dateSizeSp = 10,
            maxWidthDp = (width - 14f).coerceIn(70f, 120f),
            alarmAction = alarmAction,
            center = true,
        )
        Row(
            modifier =
                GlanceModifier
                    .padding(top = 2.dp)
                    .clickable(homeAction),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ConditionIcon(current.condition, current.isDay, colors.secondary, (28 * scale).roundToInt())
            Spacer(GlanceModifier.width((3 * scale).dp))
            WidgetText(temperature, colors.onSurface, (32 * scale).roundToInt(), FontWeight.Bold)
        }
        WidgetText(
            text = condition,
            color = colors.onSurface,
            fontSize = (13 * scale).roundToInt(),
            modifier = GlanceModifier.padding(top = 1.dp).clickable(homeAction),
            textAlign = TextAlign.Center,
        )
        if (config.showFeels && !tight) {
            WidgetText(
                text = context.getString(R.string.notification_feels, feels),
                color = colors.onSurface,
                fontSize = (12 * scale).roundToInt(),
                modifier = GlanceModifier.padding(top = 1.dp).clickable(homeAction),
                textAlign = TextAlign.Center,
            )
        }
        if (height >= 195f && todayRange != null) {
            WidgetText(
                text = todayRange,
                color = colors.secondary,
                fontSize = (12 * scale).roundToInt(),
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
    now: Instant,
    dense: Boolean,
    refreshing: Boolean,
    rootModifier: GlanceModifier,
    homeAction: Action,
    alarmAction: Action?,
) {
    val size = LocalSize.current
    val width = size.width.value
    val height = size.height.value
    val bodyScale = minOf(width / 300f, height / 125f).coerceIn(1f, 1.45f)
    val clockScale = minOf(width / 360f, height / 150f).coerceIn(1f, 1.6f)
    val padding = (width * 0.03f).coerceIn(8f, 14f).dp
    val verticalPadding = if (height < 175f) 9f else padding.value
    val current = snapshot.current
    val temperature =
        WeatherFormat.temperatureShort(
            context,
            current.temperatureC,
            settings.temperatureUnit,
            signed = true,
        )
    val condition = WeatherFormat.condition(context, current.condition)
    val feels = WeatherFormat.temperatureShort(context, current.feelsLikeC, settings.temperatureUnit, signed = true)
    val place = location?.name?.takeIf { it.isNotBlank() }
    val detail =
        buildString {
            append(condition)
            if (config.showFeels && !dense) {
                append(" · ")
                append(context.getString(R.string.notification_feels, feels))
            }
        }
    val extraLine =
        if (height >= 250f && !dense) {
            context.getString(
                R.string.widget_wind,
                WeatherFormat.wind(context, current.windMs, settings.windUnit),
                current.humidityPercent,
            )
        } else {
            null
        }
    val dayCount = (width / 78f).toInt().coerceIn(3, 5)
    val days = upcomingDays(snapshot, today, dayCount)
    val dayWidth = (width - padding.value * 2) / dayCount
    val heightFactor = (height / 135f).coerceIn(0.9f, 1.4f)
    val maxTempChars =
        days
            .maxOfOrNull {
                WeatherFormat
                    .temperatureShort(context, it.tempMaxC, settings.temperatureUnit, signed = true)
                    .length +
                    WeatherFormat
                        .temperatureShort(context, it.tempMinC, settings.temperatureUnit, signed = true)
                        .length
            }?.coerceAtLeast(6) ?: 6
    val iconDp = (28f * heightFactor).coerceIn(16f, 24f).roundToInt()
    val tempFont =
        minOf(
            (dayWidth * 0.94f - iconDp - 4f) / (maxTempChars * 0.30f),
            30f * heightFactor,
        ).coerceIn(14f, 30f)
    val labelFont = (tempFont * 0.82f).coerceIn(12f, 24f)
    val precipFont = (tempFont * 0.66f).coerceIn(11f, 20f)
    val dateFont = (labelFont * 0.82f).coerceIn(11f, 18f)
    val showPrecipLine = config.showPrecip && !dense && height >= 185f
    val showDates = !dense && height >= 185f
    val showHourly = !dense && height >= 250f
    val upcomingHours =
        if (showHourly) {
            snapshot.hourly
                .filter { !it.time.isBefore(now) }
                .take(6)
                .ifEmpty { snapshot.hourly.take(6) }
        } else {
            emptyList()
        }
    val hourCellWidth = (width - padding.value * 2) / 6f
    val hourFont = (hourCellWidth / 2.9f).coerceIn(13f, 20f)
    val hourIconDp = (hourFont * 1.15f).roundToInt().coerceIn(14, 22)
    val sectionGap = ((height - 185f) / 7f).coerceIn(8f, 22f).dp
    Column(
        modifier = rootModifier.padding(horizontal = padding.value.dp, vertical = verticalPadding.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WidgetClock(
                context = context,
                colors = colors,
                date = WeatherFormat.widgetDateLabel(context, now.atZone(ZoneId.systemDefault()).toLocalDate()),
                timeSizeSp = (56 * clockScale).roundToInt(),
                dateSizeSp = (26 * clockScale).roundToInt().coerceIn(24, 30),
                maxWidthDp = (width * 0.42f).coerceIn(110f, 180f),
                alarmAction = alarmAction,
            )
            Spacer(GlanceModifier.width((8 * bodyScale).dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(GlanceModifier.defaultWeight())
                    Row(
                        modifier = GlanceModifier.clickable(homeAction),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ConditionIcon(
                            current.condition,
                            current.isDay,
                            colors.secondary,
                            (36 * bodyScale).roundToInt(),
                        )
                        Spacer(GlanceModifier.width((4 * bodyScale).dp))
                        WidgetText(temperature, colors.onSurface, (46 * bodyScale).roundToInt(), FontWeight.Bold)
                    }
                }
                Row(
                    modifier = GlanceModifier.fillMaxWidth().padding(top = 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(GlanceModifier.defaultWeight())
                    Column(horizontalAlignment = Alignment.End) {
                        WidgetText(
                            text = detail,
                            color = colors.onSurface,
                            fontSize = (15 * bodyScale).roundToInt(),
                            fontWeight = FontWeight.Medium,
                            modifier = GlanceModifier.clickable(homeAction),
                            textAlign = TextAlign.End,
                        )
                        if (extraLine != null) {
                            WidgetText(
                                text = extraLine,
                                color = colors.secondary,
                                fontSize = (12 * bodyScale).roundToInt(),
                                modifier = GlanceModifier.padding(top = 1.dp).clickable(homeAction),
                                textAlign = TextAlign.End,
                            )
                        }
                        if (place != null) {
                            WidgetText(
                                text = place,
                                color = colors.secondary,
                                fontSize = (13 * bodyScale).roundToInt(),
                                modifier = GlanceModifier.padding(top = 1.dp).clickable(homeAction),
                                textAlign = TextAlign.End,
                            )
                        }
                    }
                    RefreshControl(context = context, colors = colors, refreshing = refreshing)
                }
            }
        }
        if (upcomingHours.isNotEmpty()) {
            Row(
                modifier =
                    GlanceModifier
                        .fillMaxWidth()
                        .padding(
                            top =
                                if (upcomingHours.isNotEmpty()) {
                                    sectionGap
                                } else if (height < 175f) {
                                    4.dp
                                } else {
                                    (7 * bodyScale).dp
                                },
                        ),
            ) {
                upcomingHours.forEach { hour ->
                    val hourTemp =
                        WeatherFormat.temperatureShort(
                            context,
                            hour.temperatureC,
                            settings.temperatureUnit,
                            signed = true,
                        )
                    val hourTime = WeatherFormat.time(hour.time, zone)
                    val hourCondition = WeatherFormat.condition(context, hour.condition)
                    Column(
                        modifier =
                            GlanceModifier
                                .defaultWeight()
                                .clickable(
                                    actionStartActivity(
                                        widgetIntent(context, "weather://home?hour=${hour.time.toEpochMilli()}"),
                                    ),
                                ).semantics {
                                    contentDescription = "$hourTime, $hourTemp, $hourCondition"
                                },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        WidgetText(
                            text = hourTime,
                            color = colors.secondary,
                            fontSize = hourFont.roundToInt(),
                            textAlign = TextAlign.Center,
                        )
                        ConditionIcon(
                            condition = hour.condition,
                            isDay = hour.isDay,
                            color = colors.secondary,
                            sizeDp = hourIconDp,
                        )
                        WidgetText(
                            text = hourTemp,
                            color = colors.onSurface,
                            fontSize = (hourFont + 2f).roundToInt(),
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
        Row(
            modifier =
                GlanceModifier
                    .fillMaxWidth()
                    .padding(
                        top =
                            if (upcomingHours.isNotEmpty()) {
                                sectionGap
                            } else if (height <
                                175f
                            ) {
                                3.dp
                            } else {
                                (5 * bodyScale).dp
                            },
                    ),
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
                    labelFont = labelFont,
                    dateFont = dateFont,
                    tempFont = tempFont,
                    precipFont = precipFont,
                    iconDp = iconDp,
                    showDate = showDates,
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
    maxWidthDp: Float,
    alarmAction: Action?,
    center: Boolean = false,
) {
    val metrics = context.resources.displayMetrics
    val availablePx = ((maxWidthDp - 4f) * metrics.density).coerceAtLeast(1f)
    val timePaint =
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            textSize = timeSizeSp * metrics.scaledDensity
        }
    val sampleWidthPx = timePaint.measureText("00:00").coerceAtLeast(1f)
    val fittedTimeSp =
        if (sampleWidthPx > availablePx) {
            (timeSizeSp * availablePx / sampleWidthPx * 0.98f).toInt().coerceAtLeast(10)
        } else {
            timeSizeSp
        }
    val fittedTimeWidthDp = timePaint.measureText("00:00") * fittedTimeSp / timeSizeSp / metrics.density
    val dateWidthDp =
        if (date != null) {
            val datePaint =
                android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = dateSizeSp * metrics.scaledDensity
                }
            datePaint.measureText(date) / metrics.density
        } else {
            0f
        }
    val widthDp = minOf(maxWidthDp, maxOf(fittedTimeWidthDp, dateWidthDp) + 4f).coerceAtLeast(24f)
    val remoteViews =
        RemoteViews(context.packageName, R.layout.widget_clock).apply {
            setTextViewTextSize(R.id.widget_clock_time, TypedValue.COMPLEX_UNIT_SP, fittedTimeSp.toFloat())
            setTextViewTextSize(R.id.widget_clock_date, TypedValue.COMPLEX_UNIT_SP, dateSizeSp.toFloat())
            setTextColor(R.id.widget_clock_time, colors.onSurface.toArgb())
            setTextColor(R.id.widget_clock_date, colors.onSurface.toArgb())
            setInt(R.id.widget_clock_root, "setGravity", if (center) Gravity.CENTER_HORIZONTAL else Gravity.START)
            if (date != null) {
                setTextViewText(R.id.widget_clock_date, date)
            } else {
                setViewVisibility(R.id.widget_clock_date, View.GONE)
            }
        }
    AndroidRemoteViews(
        remoteViews = remoteViews,
        modifier =
            GlanceModifier
                .width(widthDp.dp)
                .then(if (alarmAction != null) GlanceModifier.clickable(alarmAction) else GlanceModifier),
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
    labelFont: Float,
    dateFont: Float,
    tempFont: Float,
    precipFont: Float,
    iconDp: Int,
    showDate: Boolean,
    showPrecip: Boolean,
) {
    val high =
        WeatherFormat.temperatureShort(context, day.tempMaxC, settings.temperatureUnit, signed = true)
    val low =
        WeatherFormat.temperatureShort(context, day.tempMinC, settings.temperatureUnit, signed = true)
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
    val label = WeatherFormat.dayLabel(context, day.date, today, zone)
    val dateText = if (showDate) WeatherFormat.dateShort(context, day.date) else null
    Column(
        modifier =
            modifier
                .clickable(actionStartActivity(widgetIntent(context, "weather://day?date=${day.date}")))
                .semantics {
                    contentDescription =
                        listOfNotNull(
                            label,
                            dateText,
                            high,
                            low,
                            precip,
                        ).joinToString(", ")
                },
        horizontalAlignment = Alignment.Start,
    ) {
        WidgetText(
            text = label,
            color = colors.secondary,
            fontSize = labelFont.roundToInt(),
            modifier = GlanceModifier.fillMaxWidth(),
        )
        if (dateText != null) {
            WidgetText(
                text = dateText,
                color = colors.secondary,
                fontSize = dateFont.roundToInt(),
                modifier = GlanceModifier.fillMaxWidth(),
            )
        }
        Row(
            modifier = GlanceModifier.padding(top = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ConditionIcon(day.condition, true, colors.secondary, iconDp)
            Spacer(GlanceModifier.width(2.dp))
            WidgetText(
                text = high,
                color = colors.onSurface,
                fontSize = tempFont.roundToInt(),
                fontWeight = FontWeight.Medium,
            )
            Spacer(GlanceModifier.width(3.dp))
            WidgetText(
                text = low,
                color = colors.secondary,
                fontSize = tempFont.roundToInt(),
            )
        }
        if (precip != null) {
            WidgetText(
                text = precip,
                color = colors.precipitation,
                fontSize = precipFont.roundToInt(),
                modifier = GlanceModifier.padding(top = 1.dp),
            )
        }
    }
}

@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@Composable
private fun RefreshControl(
    context: Context,
    colors: WidgetColors,
    refreshing: Boolean,
) {
    val remoteViews =
        RemoteViews(context.packageName, R.layout.widget_refresh).apply {
            if (refreshing) {
                setViewVisibility(R.id.widget_refresh_icon, View.GONE)
                setViewVisibility(R.id.widget_refresh_progress, View.VISIBLE)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setColorStateList(
                        R.id.widget_refresh_progress,
                        "setProgressTintList",
                        ColorStateList.valueOf(colors.primary.toArgb()),
                    )
                }
            } else {
                setViewVisibility(R.id.widget_refresh_progress, View.GONE)
                setViewVisibility(R.id.widget_refresh_icon, View.VISIBLE)
                setImageViewResource(R.id.widget_refresh_icon, R.drawable.ic_widget_refresh)
                setInt(R.id.widget_refresh_icon, "setColorFilter", colors.primary.toArgb())
            }
        }
    AndroidRemoteViews(
        remoteViews = remoteViews,
        modifier =
            GlanceModifier
                .size(48.dp)
                .semantics {
                    contentDescription =
                        context.getString(if (refreshing) R.string.widget_refreshing else R.string.widget_refresh)
                }.clickable(actionRunCallback<RefreshAction>()),
    )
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
