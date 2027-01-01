package dev.sapphiron.weather.feature.weather

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.sapphiron.weather.core.ui.WeatherFormat
import dev.sapphiron.weather.core.ui.WeatherIcon
import dev.sapphiron.weather.designsystem.LocalSynopChartColors
import dev.sapphiron.weather.designsystem.SynopPageHeader
import dev.sapphiron.weather.domain.model.DailyForecast
import dev.sapphiron.weather.domain.model.HourlyPoint
import dev.sapphiron.weather.domain.model.WeatherSnapshot
import dev.sapphiron.weather.domain.settings.PrecipUnit
import dev.sapphiron.weather.domain.settings.PressureUnit
import dev.sapphiron.weather.domain.settings.Settings
import dev.sapphiron.weather.domain.settings.TemperatureUnit
import dev.sapphiron.weather.domain.settings.ThemeMode
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
fun DaysRoute(
    openDateKey: String? = null,
    onOpenDateConsumed: () -> Unit = {},
    onBack: () -> Unit = {},
    viewModel: WeatherViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DaysScreen(
        state = state,
        onRefresh = viewModel::refresh,
        openDateKey = openDateKey,
        onOpenDateConsumed = onOpenDateConsumed,
        onBack = onBack,
    )
}

@Composable
fun DaysScreen(
    state: WeatherUiState,
    onRefresh: () -> Unit,
    openDateKey: String? = null,
    onOpenDateConsumed: () -> Unit = {},
    onBack: () -> Unit = {},
) {
    val darkTheme =
        when (state.settings.themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    val snapshot = state.snapshot
    val background =
        weatherBackgroundBrush(
            condition = snapshot?.current?.condition,
            isDay = snapshot?.current?.isDay ?: true,
            darkTheme = darkTheme,
        )
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(background),
    ) {
        when {
            snapshot != null -> {
                DaysContent(
                    state = state,
                    snapshot = snapshot,
                    openDateKey = openDateKey,
                    onOpenDateConsumed = onOpenDateConsumed,
                    onBack = onBack,
                )
            }

            state.error != null -> {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.error_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.error_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Button(onClick = onRefresh) {
                        Text(stringResource(R.string.retry))
                    }
                }
            }

            else -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
private fun DaysContent(
    state: WeatherUiState,
    snapshot: WeatherSnapshot,
    openDateKey: String?,
    onOpenDateConsumed: () -> Unit,
    onBack: () -> Unit,
) {
    val settings = state.settings
    val zone =
        remember(state.location?.timezone) {
            runCatching { ZoneId.of(state.location?.timezone ?: DEFAULT_ZONE) }.getOrDefault(ZoneId.of(DEFAULT_ZONE))
        }
    val today =
        remember(snapshot.fetchedAt, zone) {
            LocalDate.now(zone)
        }
    val days =
        remember(snapshot.daily, today) {
            snapshot.daily.filter { !it.date.isBefore(today) }.ifEmpty { snapshot.daily }
        }
    if (days.isEmpty()) {
        return
    }
    val hourlyByDate =
        remember(snapshot.hourly, zone) {
            snapshot.hourly.groupBy { hour -> hour.time.atZone(zone).toLocalDate() }
        }
    val initialPage =
        remember(days) {
            days.indexOfFirst { it.date.toString() == openDateKey }.takeIf { it >= 0 } ?: 0
        }
    val pagerState = rememberPagerState(initialPage = initialPage) { days.size }
    val scope = rememberCoroutineScope()
    LaunchedEffect(openDateKey) {
        if (openDateKey != null) {
            val index = days.indexOfFirst { it.date.toString() == openDateKey }
            if (index >= 0) {
                pagerState.scrollToPage(index)
            }
            onOpenDateConsumed()
        }
    }
    val currentDay = days[pagerState.currentPage.coerceIn(0, days.lastIndex)]
    val locationName =
        if (state.location?.id == "current") {
            state.location
                ?.name
                ?.takeIf { it.isNotBlank() }
                ?: stringResource(R.string.current_location)
        } else {
            state.location?.name.orEmpty()
        }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SynopPageHeader(
            title = stringResource(R.string.days_page_title),
            subtitle = locationName.takeIf { it.isNotEmpty() },
            onBack = onBack,
        )
        DaySelector(
            days = days,
            selectedDate = currentDay.date,
            today = today,
            zone = zone,
            onSelect = { date ->
                val index = days.indexOfFirst { it.date == date }
                if (index >= 0) {
                    scope.launch { pagerState.animateScrollToPage(index) }
                }
            },
        )
        HorizontalPager(
            state = pagerState,
            pageSpacing = 16.dp,
            beyondViewportPageCount = 1,
            key = { page -> days[page].date },
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) { page ->
            val day = days[page]
            val isActive = pagerState.settledPage == page
            DayPage(
                day = day,
                hours = hourlyByDate[day.date].orEmpty(),
                snapshot = snapshot,
                settings = settings,
                zone = zone,
                today = today,
                isActive = isActive,
            )
        }
    }
}

@Composable
private fun DayPage(
    day: DailyForecast,
    hours: List<HourlyPoint>,
    snapshot: WeatherSnapshot,
    settings: Settings,
    zone: ZoneId,
    today: LocalDate,
    isActive: Boolean,
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var wasActive by remember { mutableStateOf(isActive) }
    LaunchedEffect(isActive) {
        if (isActive && !wasActive) {
            listState.scrollToItem(0)
        }
        wasActive = isActive
    }
    val detail = remember(day, hours) { buildDayDetail(day, hours) }
    val isToday = day.date == today
    val chartHours =
        remember(detail.hours, snapshot.hourly, day.date, today, snapshot.current.time, zone) {
            if (day.date != today) {
                detail.hours
            } else {
                val nowLocal = snapshot.current.time.atZone(zone)
                val nowHour = nowLocal.hour + nowLocal.minute / 60f + nowLocal.second / 3600f
                val endHour = dayChartEndHour(nowHour)
                val nextHours =
                    if (endHour > 24f) {
                        snapshot.hourly
                            .filter { it.time.atZone(zone).toLocalDate() == day.date.plusDays(1) }
                            .filter { hour ->
                                val local = hour.time.atZone(zone)
                                (24f + local.hour + local.minute / 60f) <= endHour
                            }
                    } else {
                        emptyList()
                    }
                detail.hours + nextHours
            }
        }
    val defaultHourIndex =
        remember(day.date, hours, today, snapshot.current.time, zone) {
            if (hours.isEmpty()) {
                0
            } else {
                val targetHour =
                    if (day.date == today) {
                        snapshot.current.time
                            .atZone(zone)
                            .hour
                    } else {
                        12
                    }
                hours.indices.minByOrNull { index ->
                    abs(hours[index].time.atZone(zone).hour - targetHour)
                } ?: 0
            }
        }
    var selectedHourMillis by rememberSaveable(day.date.toString()) { mutableStateOf<Long?>(null) }
    var expandedHourMillis by remember(day.date) { mutableStateOf<Long?>(null) }
    val selectedHourIndex = nearestHourIndex(chartHours, selectedHourMillis) ?: defaultHourIndex
    val safeSelectedHour = selectedHourIndex.coerceIn(0, (chartHours.size - 1).coerceAtLeast(0))
    val selectHour: (Int) -> Unit = { index ->
        selectedHourMillis =
            chartHours
                .getOrNull(index)
                ?.time
                ?.toEpochMilli()
        expandedHourMillis = null
    }
    val toggleHour: (Int) -> Unit = { index ->
        val millis =
            detail.hours
                .getOrNull(index)
                ?.time
                ?.toEpochMilli()
        expandedHourMillis = if (expandedHourMillis == millis) null else millis
        selectedHourMillis = millis
    }
    val dayStart =
        remember(day.date, zone) {
            day.date.atStartOfDay(zone).toInstant()
        }
    val domainStart =
        remember(chartHours, dayStart, zone) {
            chartHours
                .firstOrNull()
                ?.time
                ?.atZone(zone)
                ?.let { local -> (local.hour + local.minute / 60f) / 24f }
                ?: 0f
        }
    val domainEnd =
        remember(day.date, today, snapshot.current.time, zone) {
            if (day.date == today) {
                val local = snapshot.current.time.atZone(zone)
                val nowHour = local.hour + local.minute / 60f + local.second / 3600f
                dayChartEndHour(nowHour) / 24f
            } else {
                1f
            }
        }
    val nowFraction =
        remember(day.date, today, snapshot.current.time, zone) {
            if (day.date == today) {
                val local = snapshot.current.time.atZone(zone)
                (local.hour + local.minute / 60f + local.second / 3600f) / 24f
            } else {
                null
            }
        }

    val sectionGap = Modifier.padding(bottom = 12.dp)
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 12.dp),
    ) {
        item(key = "header") {
            Box(sectionGap) {
                DayHeader(detail = detail, today = today, zone = zone, context = context)
            }
        }
        item(key = "metrics") {
            Box(sectionGap) {
                DayMetricsGrid(detail = detail, settings = settings)
            }
        }
        if (detail.hours.isNotEmpty()) {
            item(key = "plan") {
                Box(sectionGap) {
                    DayPlanCard(detail = detail, settings = settings, zone = zone)
                }
            }
        }
        if (detail.hours.size >= 2) {
            val atNow = isToday && safeSelectedHour == defaultHourIndex
            val resetToNow = { selectHour(defaultHourIndex) }
            item(key = "temp-chart") {
                Box(sectionGap) {
                    DayTemperatureChart(
                        hours = chartHours,
                        dayStart = dayStart,
                        settings = settings,
                        zone = zone,
                        selectedIndex = safeSelectedHour,
                        nowFraction = nowFraction,
                        domainStart = domainStart,
                        domainEnd = domainEnd,
                        atNow = atNow,
                        onResetToNow = resetToNow,
                        onSelect = selectHour,
                    )
                }
            }
            item(key = "precip-chart") {
                Box(sectionGap) {
                    DayPrecipitationChart(
                        hours = chartHours,
                        dayStart = dayStart,
                        settings = settings,
                        zone = zone,
                        selectedIndex = safeSelectedHour,
                        nowFraction = nowFraction,
                        domainStart = domainStart,
                        domainEnd = domainEnd,
                        atNow = atNow,
                        onResetToNow = resetToNow,
                        onSelect = selectHour,
                    )
                }
            }
            item(key = "pressure-chart") {
                Box(sectionGap) {
                    DayPressureChart(
                        hours = chartHours,
                        dayStart = dayStart,
                        settings = settings,
                        zone = zone,
                        selectedIndex = safeSelectedHour,
                        nowFraction = nowFraction,
                        domainStart = domainStart,
                        domainEnd = domainEnd,
                        atNow = atNow,
                        onResetToNow = resetToNow,
                        onSelect = selectHour,
                    )
                }
            }
        }
        val listSelectedIndex =
            detail.hours.indexOfFirst { it.time == chartHours.getOrNull(safeSelectedHour)?.time }
        item(key = "hourly-title") {
            Box(sectionGap) {
                Text(
                    text = stringResource(R.string.days_hourly_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        if (detail.hours.isNotEmpty()) {
            val firstHour =
                detail.hours
                    .first()
                    .time
                    .atZone(zone)
                    .hour
            if (firstHour > 0) {
                item(key = "partial-note") {
                    Box(sectionGap) {
                        Text(
                            text =
                                stringResource(
                                    R.string.days_partial_hours,
                                    WeatherFormat.hourShort(context, firstHour),
                                ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            itemsIndexed(detail.hours, key = { _, hour -> hour.time.toEpochMilli() }) { index, hour ->
                val millis = hour.time.toEpochMilli()
                DayHourRow(
                    hour = hour,
                    settings = settings,
                    zone = zone,
                    selected = index == listSelectedIndex,
                    expanded = expandedHourMillis == millis,
                    showDivider = index != detail.hours.lastIndex,
                    onClick = { toggleHour(index) },
                )
            }
        }
    }
}

@Composable
private fun DaySelector(
    days: List<DailyForecast>,
    selectedDate: LocalDate,
    today: LocalDate,
    zone: ZoneId,
    onSelect: (LocalDate) -> Unit,
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    LaunchedEffect(selectedDate, days) {
        val index = days.indexOfFirst { it.date == selectedDate }
        if (index >= 0) {
            listState.animateScrollToItem(index)
        }
    }
    LazyRow(
        state = listState,
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(days, key = { it.date }) { day ->
            val selected = day.date == selectedDate
            val containerColor by animateColorAsState(
                targetValue =
                    if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
                    },
                label = "daySelectorColor",
            )
            val contentColor =
                if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            Column(
                modifier =
                    Modifier
                        .width(96.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(containerColor)
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            onClick = { onSelect(day.date) },
                        ).padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = WeatherFormat.dayLabel(context, day.date, today, zone, fullWeekday = false),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1,
                )
                Text(
                    text = WeatherFormat.dateShort(context, day.date),
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.74f),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun DayHeader(
    detail: DayDetail,
    today: LocalDate,
    zone: ZoneId,
    context: android.content.Context,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text =
                stringResource(
                    R.string.days_day_heading,
                    WeatherFormat.dayLabel(context, detail.date, today, zone, fullWeekday = true),
                    WeatherFormat.dateLabel(context, detail.date),
                ),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            WeatherIcon(
                condition = detail.day.condition,
                isDay = true,
                modifier = Modifier.size(44.dp),
            )
            Text(
                text = WeatherFormat.condition(context, detail.day.condition),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DayMetricsGrid(
    detail: DayDetail,
    settings: Settings,
) {
    val context = LocalContext.current
    val unit = settings.temperatureUnit
    val temperatureMin = WeatherFormat.temperatureShort(context, detail.day.tempMinC, unit)
    val temperatureMax = WeatherFormat.temperatureShort(context, detail.day.tempMaxC, unit)
    val temperatureValue = if (temperatureMin == temperatureMax) temperatureMin else "$temperatureMin…$temperatureMax"
    val temperatureSupporting =
        detail.avgTemperatureC
            ?.let {
                stringResource(
                    R.string.days_avg_temperature,
                    WeatherFormat.temperatureExact(context, it, unit),
                )
            }.orEmpty()
    val pressureValue =
        detail.avgPressureHpa?.let {
            WeatherFormat.pressure(context, it, settings.pressureUnit)
        } ?: "—"
    val pressureSupporting =
        if (detail.minPressureHpa != null && detail.maxPressureHpa != null) {
            WeatherFormat.pressureRange(
                context,
                detail.minPressureHpa,
                detail.maxPressureHpa,
                settings.pressureUnit,
            )
        } else {
            ""
        }
    val precipitationValue = WeatherFormat.precipitation(context, detail.day.precipSumMm, settings.precipUnit)
    val precipitationSupporting =
        detail.day.precipProbabilityMax?.let {
            stringResource(R.string.detail_precipitation_supporting, it)
        } ?: "—"
    val windValue = WeatherFormat.wind(context, detail.day.windMaxMs, settings.windUnit)
    val windSupporting =
        stringResource(
            R.string.days_wind_supporting,
            WeatherFormat.windDirection(context, detail.day.windDirDeg),
            WeatherFormat.wind(context, detail.day.windGustMaxMs, settings.windUnit),
        )
    val humidityValue = detail.avgHumidity?.let { "$it%" } ?: "—"
    val humiditySupporting =
        if (detail.minHumidity != null && detail.maxHumidity != null) {
            if (detail.minHumidity == detail.maxHumidity) {
                "${detail.minHumidity}%"
            } else {
                stringResource(R.string.days_min_max_percent, detail.minHumidity, detail.maxHumidity)
            }
        } else {
            ""
        }

    val cloudValue = detail.avgCloudCover?.let { "$it%" } ?: "—"
    val cloudSupporting =
        if (detail.minCloudCover != null && detail.maxCloudCover != null) {
            if (detail.minCloudCover == detail.maxCloudCover) {
                "${detail.minCloudCover}%"
            } else {
                stringResource(R.string.days_min_max_percent, detail.minCloudCover, detail.maxCloudCover)
            }
        } else {
            ""
        }

    val feelsMinC = detail.day.feelsLikeMinC
    val feelsMaxC = detail.day.feelsLikeMaxC
    val feelsValue =
        if (feelsMinC != null && feelsMaxC != null) {
            val feelsMin = WeatherFormat.temperatureShort(context, feelsMinC, unit)
            val feelsMax = WeatherFormat.temperatureShort(context, feelsMaxC, unit)
            if (feelsMin == feelsMax) feelsMin else "$feelsMin…$feelsMax"
        } else {
            "—"
        }
    val uvIndexValue = detail.day.uvIndexMax?.let { uvValue(it) } ?: "—"
    val uvSupporting =
        detail.day.uvIndexMax?.let { stringResource(uvLevel(it).labelRes()) } ?: ""

    val metrics =
        listOf(
            MetricData(stringResource(R.string.daily_temperature_title), temperatureValue, temperatureSupporting),
            MetricData(stringResource(R.string.detail_feels), feelsValue, ""),
            MetricData(stringResource(R.string.detail_pressure), pressureValue, pressureSupporting),
            MetricData(stringResource(R.string.daily_precip_title), precipitationValue, precipitationSupporting),
            MetricData(stringResource(R.string.detail_wind), windValue, windSupporting),
            MetricData(stringResource(R.string.detail_humidity), humidityValue, humiditySupporting),
            MetricData(stringResource(R.string.detail_cloud), cloudValue, cloudSupporting),
            MetricData(stringResource(R.string.uv_index), uvIndexValue, uvSupporting),
        )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        metrics.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { metric ->
                    DayMetricCard(
                        title = metric.title,
                        value = metric.value,
                        supporting = metric.supporting,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                if (row.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DayPlanCard(
    detail: DayDetail,
    settings: Settings,
    zone: ZoneId,
) {
    val context = LocalContext.current
    val plan = remember(detail.hours, zone) { buildDayPlan(detail.hours, zone) } ?: return
    val dryWindow = plan.dryWindow
    val dryValue =
        when {
            dryWindow == null -> {
                stringResource(R.string.days_plan_dry_none)
            }

            dryWindow.startHour == 0 && dryWindow.endHour >= 24 -> {
                stringResource(R.string.days_plan_dry_all_day)
            }

            else -> {
                stringResource(
                    R.string.days_plan_dry_range,
                    WeatherFormat.hourShort(context, dryWindow.startHour),
                    WeatherFormat.hourShort(context, dryWindow.endHour),
                )
            }
        }
    val drySupport =
        if (dryWindow == null) {
            stringResource(R.string.days_plan_dry_support_none)
        } else {
            dryWindow.maxProbabilityPercent
                ?.let {
                    stringResource(R.string.days_plan_dry_support, it)
                }.orEmpty()
        }
    val warmestValue =
        stringResource(
            R.string.days_plan_warmest_value,
            WeatherFormat.hourShort(context, plan.warmestHour),
            WeatherFormat.temperatureShort(context, plan.warmestTemperatureC, settings.temperatureUnit),
        )
    val warmestSupport =
        stringResource(
            R.string.feels_like,
            WeatherFormat.temperatureShort(context, plan.warmestFeelsLikeC, settings.temperatureUnit),
        )
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.days_plan_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DayPlanMetric(
                    title = stringResource(R.string.days_plan_dry),
                    value = dryValue,
                    supporting = drySupport,
                    modifier = Modifier.weight(1f),
                )
                DayPlanMetric(
                    title = stringResource(R.string.days_plan_warmest),
                    value = warmestValue,
                    supporting = warmestSupport,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DayPlanMetric(
    title: String,
    value: String,
    supporting: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        if (supporting.isNotEmpty()) {
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private data class MetricData(
    val title: String,
    val value: String,
    val supporting: String,
)

@Composable
private fun DayMetricCard(
    title: String,
    value: String,
    supporting: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (supporting.isNotEmpty()) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

internal const val DAY_CHART_MIN_HORIZON_HOURS = 12f

internal fun dayChartEndHour(nowHour: Float): Float = maxOf(24f, ceil(nowHour + DAY_CHART_MIN_HORIZON_HOURS))

private fun dayHourFraction(
    dayStart: Instant,
    time: Instant,
): Float = Duration.between(dayStart, time).toMinutes() / (24f * 60f)

private fun dayChartAxisHours(
    domainStart: Float,
    domainEnd: Float,
): List<Int> {
    val startHour = domainStart * 24f
    val endHour = domainEnd * 24f
    if (startHour <= 0.001f && abs(endHour - 24f) < 0.001f) {
        return listOf(0, 6, 12, 18, 24)
    }
    val span = (endHour - startHour).coerceAtLeast(1f)
    val intervals =
        when {
            span >= 18f -> 5
            span >= 10f -> 4
            span >= 6f -> 3
            else -> 2
        }
    return (0..intervals)
        .map { index -> (startHour + span * index / intervals).roundToInt() }
        .map { hour -> if (hour == 24) 24 else hour % 24 }
        .distinct()
}

private data class DayChartPoint(
    val fraction: Float,
    val value: Float,
    val valueLabel: String,
    val timeLabel: String,
)

@Composable
private fun DayTemperatureChart(
    hours: List<HourlyPoint>,
    dayStart: Instant,
    settings: Settings,
    zone: ZoneId,
    selectedIndex: Int,
    nowFraction: Float?,
    domainStart: Float,
    domainEnd: Float,
    atNow: Boolean,
    onResetToNow: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    val context = LocalContext.current
    val unit = settings.temperatureUnit
    val axis =
        remember(hours, unit) {
            val temps = hours.map { it.temperatureC.toFloat() }
            niceTemperatureAxis(temps.min(), temps.max(), unit)
        }
    val axisMin = temperatureDisplay(axis.minC, unit)
    val axisMax = temperatureDisplay(axis.maxC, unit)
    val points =
        remember(hours, dayStart, zone, unit, context) {
            hours.map { hour ->
                DayChartPoint(
                    fraction = dayHourFraction(dayStart, hour.time),
                    value = temperatureDisplay(hour.temperatureC.toFloat(), unit),
                    valueLabel = WeatherFormat.temperatureExact(context, hour.temperatureC, unit),
                    timeLabel = WeatherFormat.hourShort(context, hour.time, zone),
                )
            }
        }
    DayChartCard(
        title = stringResource(R.string.days_temperature_chart),
        yLabels =
            listOf(
                WeatherFormat.temperatureTick(context, axis.maxC.toDouble(), unit),
                WeatherFormat.temperatureTick(context, ((axis.minC + axis.maxC) / 2f).toDouble(), unit),
                WeatherFormat.temperatureTick(context, axis.minC.toDouble(), unit),
            ),
        points = points,
        axisMin = axisMin,
        axisMax = axisMax,
        lineColor = MaterialTheme.colorScheme.primary,
        fillColor = MaterialTheme.colorScheme.primary,
        selectedIndex = selectedIndex,
        nowFraction = nowFraction,
        domainStart = domainStart,
        domainEnd = domainEnd,
        atNow = atNow,
        onResetToNow = onResetToNow,
        onSelect = onSelect,
    )
}

@Composable
private fun DayPressureChart(
    hours: List<HourlyPoint>,
    dayStart: Instant,
    settings: Settings,
    zone: ZoneId,
    selectedIndex: Int,
    nowFraction: Float?,
    domainStart: Float,
    domainEnd: Float,
    atNow: Boolean,
    onResetToNow: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    val context = LocalContext.current
    val unit = settings.pressureUnit
    val values = remember(hours, unit) { hours.map { pressureDisplay(it.pressureHpa.toFloat(), unit) } }
    val axis = remember(values) { niceLinearAxis(values.min(), values.max()) }
    val points =
        remember(hours, dayStart, zone, unit, context) {
            hours.map { hour ->
                DayChartPoint(
                    fraction = dayHourFraction(dayStart, hour.time),
                    value = pressureDisplay(hour.pressureHpa.toFloat(), unit),
                    valueLabel = WeatherFormat.pressure(context, hour.pressureHpa, unit),
                    timeLabel = WeatherFormat.hourShort(context, hour.time, zone),
                )
            }
        }
    DayChartCard(
        title = stringResource(R.string.days_pressure_chart, WeatherFormat.pressureUnit(context, unit)),
        yLabels =
            listOf(
                formatWhole(axis.max),
                formatWhole((axis.min + axis.max) / 2f),
                formatWhole(axis.min),
            ),
        points = points,
        axisMin = axis.min,
        axisMax = axis.max,
        lineColor = MaterialTheme.colorScheme.tertiary,
        fillColor = MaterialTheme.colorScheme.tertiary,
        selectedIndex = selectedIndex,
        nowFraction = nowFraction,
        domainStart = domainStart,
        domainEnd = domainEnd,
        atNow = atNow,
        onResetToNow = onResetToNow,
        onSelect = onSelect,
    )
}

@Composable
private fun DayPrecipitationChart(
    hours: List<HourlyPoint>,
    dayStart: Instant,
    settings: Settings,
    zone: ZoneId,
    selectedIndex: Int,
    nowFraction: Float?,
    domainStart: Float,
    domainEnd: Float,
    atNow: Boolean,
    onResetToNow: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    val context = LocalContext.current
    val unit = settings.precipUnit
    val values =
        remember(hours, unit) {
            hours.map {
                if (unit == PrecipUnit.INCH) it.precipMm.toFloat() / 25.4f else it.precipMm.toFloat()
            }
        }
    val axisMax = remember(values) { nicePrecipitationAxisMax(values.max()) }
    val points =
        remember(hours, dayStart, zone, unit, context) {
            hours.map { hour ->
                DayChartPoint(
                    fraction = dayHourFraction(dayStart, hour.time),
                    value = if (unit == PrecipUnit.INCH) hour.precipMm.toFloat() / 25.4f else hour.precipMm.toFloat(),
                    valueLabel = WeatherFormat.precipitation(context, hour.precipMm, unit),
                    timeLabel = WeatherFormat.hourShort(context, hour.time, zone),
                )
            }
        }
    val tickFactor = if (unit == PrecipUnit.INCH) 25.4f else 1f
    val precipitationColor = LocalSynopChartColors.current.precipitation
    DayChartCard(
        title = stringResource(R.string.days_precipitation_chart, WeatherFormat.precipitationUnit(context, unit)),
        yLabels =
            listOf(
                WeatherFormat.precipitationTick(context, (axisMax * tickFactor).toDouble(), unit),
                WeatherFormat.precipitationTick(context, (axisMax * tickFactor / 2f).toDouble(), unit),
                WeatherFormat.precipitationTick(context, 0.0, unit),
            ),
        points = points,
        axisMin = 0f,
        axisMax = axisMax,
        lineColor = precipitationColor,
        fillColor = precipitationColor,
        selectedIndex = selectedIndex,
        nowFraction = nowFraction,
        domainStart = domainStart,
        domainEnd = domainEnd,
        atNow = atNow,
        onResetToNow = onResetToNow,
        bars = true,
        onSelect = onSelect,
    )
}

@Composable
private fun DayChartCard(
    title: String,
    yLabels: List<String>,
    points: List<DayChartPoint>,
    axisMin: Float,
    axisMax: Float,
    lineColor: Color,
    fillColor: Color,
    selectedIndex: Int,
    nowFraction: Float?,
    domainStart: Float,
    domainEnd: Float,
    atNow: Boolean,
    onResetToNow: () -> Unit,
    bars: Boolean = false,
    onSelect: (Int) -> Unit,
) {
    if (points.isEmpty()) {
        return
    }
    val context = LocalContext.current
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val midnightColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
    val surfaceColor = MaterialTheme.colorScheme.surface
    val markerBackground = MaterialTheme.colorScheme.inverseSurface
    val nowColor = MaterialTheme.colorScheme.secondary
    val markerValueStyle =
        MaterialTheme.typography.labelSmall.copy(
            color = MaterialTheme.colorScheme.inverseOnSurface,
            fontWeight = FontWeight.Bold,
        )
    val textMeasurer = rememberTextMeasurer()
    val safeSelected = selectedIndex.coerceIn(0, points.lastIndex)
    val selectedPoint = points[safeSelected]
    val domainSpan = (domainEnd - domainStart).coerceAtLeast(0.0001f)
    val selectedFraction = ((selectedPoint.fraction - domainStart) / domainSpan).coerceIn(0f, 1f)
    val axisHours = remember(domainStart, domainEnd) { dayChartAxisHours(domainStart, domainEnd) }
    val markerValueLayout =
        remember(selectedPoint.valueLabel, markerValueStyle, textMeasurer) {
            textMeasurer.measure(
                text = AnnotatedString(selectedPoint.valueLabel),
                style = markerValueStyle,
                maxLines = 1,
            )
        }
    val chartDescription =
        stringResource(
            R.string.chart_a11y,
            title,
            selectedPoint.timeLabel,
            selectedPoint.valueLabel,
        )
    val currentOnSelect by rememberUpdatedState(onSelect)
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (nowFraction != null) {
                    Box(
                        modifier = Modifier.height(48.dp),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        if (atNow) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Canvas(modifier = Modifier.size(width = 14.dp, height = 10.dp)) {
                                    drawLine(
                                        color = nowColor,
                                        start = Offset(0f, size.height / 2f),
                                        end = Offset(size.width, size.height / 2f),
                                        strokeWidth = 2.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        pathEffect =
                                            PathEffect.dashPathEffect(
                                                intervals = floatArrayOf(4.dp.toPx(), 3.dp.toPx()),
                                                phase = 0f,
                                            ),
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.now),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = nowColor,
                                )
                            }
                        } else {
                            TextButton(
                                onClick = onResetToNow,
                                modifier = Modifier.height(48.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.now),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.width(44.dp).height(112.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End,
                ) {
                    yLabels.forEach { label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Canvas(
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(112.dp)
                            .semantics { contentDescription = chartDescription }
                            .pointerInput(points, domainStart) {
                                detectTapGestures { position ->
                                    if (size.width > 0 && points.isNotEmpty()) {
                                        val displayFraction = (position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        val dayFraction = domainStart + displayFraction * domainSpan
                                        val nearest =
                                            points.indices.minByOrNull { index ->
                                                abs(points[index].fraction - dayFraction)
                                            } ?: 0
                                        currentOnSelect(nearest)
                                    }
                                }
                            },
                ) {
                    val top = 8.dp.toPx()
                    val bottom = size.height - 4.dp.toPx()
                    val span = axisMax - axisMin

                    fun xOf(fraction: Float): Float =
                        ((fraction - domainStart) / domainSpan).coerceIn(0f, 1f) * size.width

                    fun yOf(value: Float): Float {
                        val ratio = if (span > 0.001f) ((value - axisMin) / span).coerceIn(0f, 1f) else 0.5f
                        return top + (1f - ratio) * (bottom - top)
                    }
                    listOf(0f, 0.5f, 1f).forEach { fraction ->
                        val y = top + fraction * (bottom - top)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                    if (domainStart < 1f && domainEnd > 1f) {
                        val midnightX = xOf(1f)
                        drawLine(
                            color = midnightColor,
                            start = Offset(midnightX, top),
                            end = Offset(midnightX, bottom),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect =
                                PathEffect.dashPathEffect(
                                    intervals = floatArrayOf(4.dp.toPx(), 4.dp.toPx()),
                                    phase = 0f,
                                ),
                        )
                    }
                    if (nowFraction != null && nowFraction >= domainStart && nowFraction <= domainEnd) {
                        val nowX = xOf(nowFraction)
                        drawLine(
                            color = nowColor.copy(alpha = 0.55f),
                            start = Offset(nowX, top),
                            end = Offset(nowX, bottom),
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect =
                                PathEffect.dashPathEffect(
                                    intervals = floatArrayOf(4.dp.toPx(), 4.dp.toPx()),
                                    phase = 0f,
                                ),
                        )
                    }
                    if (bars) {
                        val barWidth =
                            minOf(12.dp.toPx(), size.width / (24f * domainSpan) * 0.55f)
                                .coerceAtLeast(2.dp.toPx())
                        val barRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        val zeroStroke = 1.5.dp.toPx()
                        points.forEachIndexed { index, point ->
                            val barTop = yOf(point.value)
                            val x = xOf(point.fraction)
                            if (bottom - barTop > 1f) {
                                drawRoundRect(
                                    color = lineColor.copy(alpha = if (index == safeSelected) 0.95f else 0.45f),
                                    topLeft = Offset(x - barWidth / 2f, barTop),
                                    size = Size(barWidth, bottom - barTop),
                                    cornerRadius = barRadius,
                                )
                            } else {
                                drawLine(
                                    color = lineColor.copy(alpha = if (index == safeSelected) 0.95f else 0.5f),
                                    start = Offset(x - barWidth / 2f, bottom - zeroStroke / 2f),
                                    end = Offset(x + barWidth / 2f, bottom - zeroStroke / 2f),
                                    strokeWidth = zeroStroke,
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                    } else if (points.size >= 2) {
                        val xs = FloatArray(points.size) { index -> xOf(points[index].fraction) }
                        val ys = FloatArray(points.size) { index -> yOf(points[index].value) }
                        val linePath = monotoneSmoothPath(xs, ys, closeToY = null)
                        val fillPath = monotoneSmoothPath(xs, ys, closeToY = bottom)
                        drawPath(
                            path = fillPath,
                            brush =
                                Brush.verticalGradient(
                                    colors = listOf(fillColor.copy(alpha = 0.24f), fillColor.copy(alpha = 0f)),
                                    startY = top,
                                    endY = bottom,
                                ),
                        )
                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style =
                                Stroke(
                                    width = 2.5.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                ),
                        )
                    }
                    val selectedX = xOf(selectedPoint.fraction)
                    val selectedY = yOf(selectedPoint.value)
                    drawLine(
                        color = lineColor.copy(alpha = 0.35f),
                        start = Offset(selectedX, top),
                        end = Offset(selectedX, bottom),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    if (!bars || selectedPoint.value > 0f) {
                        drawCircle(
                            color = surfaceColor,
                            radius = 5.5.dp.toPx(),
                            center = Offset(selectedX, selectedY),
                        )
                        drawCircle(
                            color = lineColor,
                            radius = 3.5.dp.toPx(),
                            center = Offset(selectedX, selectedY),
                        )
                    }
                    val horizontalPadding = 5.dp.toPx()
                    val verticalPadding = 2.dp.toPx()
                    val bubbleWidth = markerValueLayout.size.width + 2f * horizontalPadding
                    val bubbleHeight = markerValueLayout.size.height + 2f * verticalPadding
                    val bubbleMargin = 2.dp.toPx()
                    val bubbleLeft =
                        (selectedX - bubbleWidth / 2f).coerceIn(
                            bubbleMargin,
                            (size.width - bubbleWidth - bubbleMargin).coerceAtLeast(bubbleMargin),
                        )
                    val aboveTop = selectedY - 6.dp.toPx() - bubbleHeight
                    val belowTop = selectedY + 6.dp.toPx()
                    val desiredTop =
                        when {
                            aboveTop >= bubbleMargin -> aboveTop
                            belowTop + bubbleHeight <= size.height - bubbleMargin -> belowTop
                            else -> bubbleMargin
                        }
                    val bubbleTop =
                        desiredTop.coerceIn(
                            bubbleMargin,
                            (size.height - bubbleHeight - bubbleMargin).coerceAtLeast(bubbleMargin),
                        )
                    drawRoundRect(
                        color = markerBackground,
                        topLeft = Offset(bubbleLeft, bubbleTop),
                        size = Size(bubbleWidth, bubbleHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )
                    drawText(
                        textLayoutResult = markerValueLayout,
                        topLeft = Offset(bubbleLeft + horizontalPadding, bubbleTop + verticalPadding),
                    )
                }
            }
            ChartAxisRow(
                labels = axisHours.map { hour -> WeatherFormat.hourShort(context, hour) },
                selectedFraction = selectedFraction,
                selectedLabel = selectedPoint.timeLabel,
                selectedVisible = true,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 52.dp),
            )
        }
    }
}

@Composable
private fun DayHourRow(
    hour: HourlyPoint,
    settings: Settings,
    zone: ZoneId,
    selected: Boolean,
    expanded: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val containerColor by animateColorAsState(
        targetValue =
            if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
            } else {
                Color.Transparent
            },
        label = "hourRowColor",
    )
    Column {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(containerColor)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = WeatherFormat.hourShort(context, hour.time, zone),
                    modifier = Modifier.width(42.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color =
                        if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )
                WeatherIcon(
                    condition = hour.condition,
                    isDay = hour.isDay,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = WeatherFormat.condition(context, hour.condition),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                )
                Text(
                    text = WeatherFormat.temperatureShort(context, hour.temperatureC, settings.temperatureUnit),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(220)) + fadeIn(tween(160)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
            ) {
                val probability =
                    hour.precipProbabilityPercent?.let {
                        stringResource(R.string.precipitation_short, it)
                    } ?: "—"
                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text =
                            stringResource(
                                R.string.days_hour_metrics,
                                stringResource(
                                    R.string.feels_like,
                                    WeatherFormat.temperatureShort(
                                        context,
                                        hour.feelsLikeC,
                                        settings.temperatureUnit,
                                    ),
                                ),
                                hour.humidityPercent,
                                WeatherFormat.pressure(context, hour.pressureHpa, settings.pressureUnit),
                            ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text =
                            stringResource(
                                R.string.days_hour_precip_wind,
                                probability,
                                WeatherFormat.precipitation(context, hour.precipMm, settings.precipUnit),
                                WeatherFormat.wind(context, hour.windMs, settings.windUnit),
                            ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 10.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.10f),
            )
        }
    }
}

internal data class DayDetail(
    val date: LocalDate,
    val day: DailyForecast,
    val hours: List<HourlyPoint>,
    val avgTemperatureC: Double?,
    val avgPressureHpa: Double?,
    val minPressureHpa: Double?,
    val maxPressureHpa: Double?,
    val avgHumidity: Int?,
    val minHumidity: Int?,
    val maxHumidity: Int?,
    val avgCloudCover: Int?,
    val minCloudCover: Int?,
    val maxCloudCover: Int?,
)

internal fun buildDayDetail(
    day: DailyForecast,
    hours: List<HourlyPoint>,
): DayDetail {
    val pressures = hours.map { it.pressureHpa }
    val humidities = hours.map { it.humidityPercent }
    val clouds = hours.map { it.cloudCoverPercent }
    return DayDetail(
        date = day.date,
        day = day,
        hours = hours,
        avgTemperatureC = hours.takeIf { it.isNotEmpty() }?.let { list -> list.sumOf { it.temperatureC } / list.size },
        avgPressureHpa = pressures.takeIf { it.isNotEmpty() }?.average(),
        minPressureHpa = pressures.minOrNull(),
        maxPressureHpa = pressures.maxOrNull(),
        avgHumidity = humidities.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
        minHumidity = humidities.minOrNull(),
        maxHumidity = humidities.maxOrNull(),
        avgCloudCover = clouds.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
        minCloudCover = clouds.minOrNull(),
        maxCloudCover = clouds.maxOrNull(),
    )
}

internal data class LinearAxis(
    val min: Float,
    val max: Float,
)

internal fun niceLinearAxis(
    min: Float,
    max: Float,
): LinearAxis {
    val center = ((min + max) / 2f).roundToInt().toFloat()
    val requiredStep = maxOf(max - center, center - min)
    val step = maxOf(1f, ceil(requiredStep - 0.001f))
    return LinearAxis(center - step, center + step)
}

internal fun nicePrecipitationAxisMax(max: Float): Float {
    if (max <= 0f) {
        return 1f
    }
    var scaled = max
    var scale = 1f
    while (scaled < 1f) {
        scaled *= 10f
        scale /= 10f
    }
    while (scaled > 10f) {
        scaled /= 10f
        scale *= 10f
    }
    val nice =
        when {
            scaled <= 1f -> 1f
            scaled <= 2f -> 2f
            scaled <= 3f -> 3f
            scaled <= 4f -> 4f
            scaled <= 5f -> 5f
            scaled <= 8f -> 8f
            else -> 10f
        }
    return nice * scale
}

private fun temperatureDisplay(
    celsius: Float,
    unit: TemperatureUnit,
): Float = if (unit == TemperatureUnit.FAHRENHEIT) celsius * 9f / 5f + 32f else celsius

private fun pressureDisplay(
    hpa: Float,
    unit: PressureUnit,
): Float = if (unit == PressureUnit.MMHG) hpa * 0.75006f else hpa

private fun formatWhole(value: Float): String = String.format(Locale.getDefault(), "%.0f", value)

private const val DEFAULT_ZONE = "Europe/Moscow"
