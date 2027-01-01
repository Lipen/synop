package dev.sapphiron.weather.feature.weather

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.sapphiron.weather.core.ui.WeatherFormat
import dev.sapphiron.weather.core.ui.WeatherIcon
import dev.sapphiron.weather.domain.model.DailyForecast
import dev.sapphiron.weather.domain.model.HourlyPoint
import dev.sapphiron.weather.domain.model.WeatherSnapshot
import dev.sapphiron.weather.domain.settings.PressureUnit
import dev.sapphiron.weather.domain.settings.Settings
import dev.sapphiron.weather.domain.settings.TemperatureUnit
import dev.sapphiron.weather.domain.settings.ThemeMode
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
fun DaysRoute(viewModel: WeatherViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DaysScreen(state = state, onRefresh = viewModel::refresh)
}

@Composable
fun DaysScreen(
    state: WeatherUiState,
    onRefresh: () -> Unit,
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
                DaysContent(state = state, snapshot = snapshot)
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
) {
    val context = LocalContext.current
    val settings = state.settings
    val zone =
        remember(state.location?.timezone) {
            runCatching { ZoneId.of(state.location?.timezone ?: DEFAULT_ZONE) }.getOrDefault(ZoneId.of(DEFAULT_ZONE))
        }
    val today =
        remember(snapshot.current.time, zone) {
            snapshot.current.time
                .atZone(zone)
                .toLocalDate()
        }
    val days = snapshot.daily
    if (days.isEmpty()) {
        return
    }
    val hourlyByDate =
        remember(snapshot.hourly, zone) {
            snapshot.hourly.groupBy { hour -> hour.time.atZone(zone).toLocalDate() }
        }
    var selectedDateKey by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedDay = days.firstOrNull { it.date.toString() == selectedDateKey } ?: days.first()
    val selectedHours = hourlyByDate[selectedDay.date].orEmpty()
    val detail = remember(selectedDay, selectedHours) { buildDayDetail(selectedDay, selectedHours) }
    val locationName =
        if (state.location?.id == "current") {
            stringResource(R.string.current_location)
        } else {
            state.location?.name.orEmpty()
        }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (locationName.isNotEmpty()) {
            Text(
                text = locationName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DaySelector(
            days = days,
            selectedDate = selectedDay.date,
            today = today,
            zone = zone,
            onSelect = { date -> selectedDateKey = date.toString() },
        )
        DayHeader(detail = detail, today = today, zone = zone, context = context)
        DayMetricsGrid(detail = detail, settings = settings)
        if (detail.hours.size >= 2) {
            DayTemperatureChart(detail = detail, settings = settings, zone = zone)
            DayPressureChart(detail = detail, settings = settings, zone = zone)
        }
        Text(
            text = stringResource(R.string.days_hourly_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        if (detail.hours.isNotEmpty()) {
            val firstHour =
                detail.hours
                    .first()
                    .time
                    .atZone(zone)
                    .hour
            if (firstHour > 0) {
                Text(
                    text = stringResource(R.string.days_partial_hours, WeatherFormat.hourShort(context, firstHour)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DayHoursList(hours = detail.hours, settings = settings, zone = zone)
        }
        Spacer(Modifier.height(12.dp))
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
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        days.forEach { day ->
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
                        .width(112.dp)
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
                    text = WeatherFormat.dayLabel(context, day.date, today, zone, fullWeekday = true),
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
            stringResource(R.string.days_min_max_percent, detail.minHumidity, detail.maxHumidity)
        } else {
            ""
        }
    val cloudValue = detail.avgCloudCover?.let { "$it%" } ?: "—"
    val cloudSupporting =
        if (detail.minCloudCover != null && detail.maxCloudCover != null) {
            stringResource(R.string.days_min_max_percent, detail.minCloudCover, detail.maxCloudCover)
        } else {
            ""
        }

    val metrics =
        listOf(
            MetricData(stringResource(R.string.daily_temperature_title), temperatureValue, temperatureSupporting),
            MetricData(stringResource(R.string.detail_pressure), pressureValue, pressureSupporting),
            MetricData(stringResource(R.string.daily_precip_title), precipitationValue, precipitationSupporting),
            MetricData(stringResource(R.string.detail_wind), windValue, windSupporting),
            MetricData(stringResource(R.string.detail_humidity), humidityValue, humiditySupporting),
            MetricData(stringResource(R.string.detail_cloud), cloudValue, cloudSupporting),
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

@Composable
private fun DayTemperatureChart(
    detail: DayDetail,
    settings: Settings,
    zone: ZoneId,
) {
    val context = LocalContext.current
    val unit = settings.temperatureUnit
    val axis =
        remember(detail.hours, unit) {
            val temps = detail.hours.map { it.temperatureC.toFloat() }
            niceTemperatureAxis(temps.min(), temps.max(), unit)
        }
    val axisMin = temperatureDisplay(axis.minC, unit)
    val axisMax = temperatureDisplay(axis.maxC, unit)
    val points =
        remember(detail.hours, zone, unit) {
            detail.hours.map { hour ->
                val local = hour.time.atZone(zone)
                val fraction = (local.hour + local.minute / 60f) / 24f
                fraction to temperatureDisplay(hour.temperatureC.toFloat(), unit)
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
    )
}

@Composable
private fun DayPressureChart(
    detail: DayDetail,
    settings: Settings,
    zone: ZoneId,
) {
    val context = LocalContext.current
    val unit = settings.pressureUnit
    val values = detail.hours.map { pressureDisplay(it.pressureHpa.toFloat(), unit) }
    val axis = remember(values) { niceLinearAxis(values.min(), values.max()) }
    val points =
        remember(detail.hours, zone, unit) {
            detail.hours.map { hour ->
                val local = hour.time.atZone(zone)
                val fraction = (local.hour + local.minute / 60f) / 24f
                fraction to pressureDisplay(hour.pressureHpa.toFloat(), unit)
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
    )
}

@Composable
private fun DayChartCard(
    title: String,
    yLabels: List<String>,
    points: List<Pair<Float, Float>>,
    axisMin: Float,
    axisMax: Float,
    lineColor: Color,
    fillColor: Color,
) {
    val context = LocalContext.current
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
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
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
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
                            .height(112.dp),
                ) {
                    if (points.isEmpty()) {
                        return@Canvas
                    }
                    val top = 8.dp.toPx()
                    val bottom = size.height - 4.dp.toPx()
                    val span = axisMax - axisMin

                    fun xOf(fraction: Float): Float = fraction.coerceIn(0f, 1f) * size.width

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
                    if (points.size == 1) {
                        drawCircle(
                            color = lineColor,
                            radius = 3.dp.toPx(),
                            center = Offset(xOf(points[0].first), yOf(points[0].second)),
                        )
                        return@Canvas
                    }
                    val xs = FloatArray(points.size) { index -> xOf(points[index].first) }
                    val ys = FloatArray(points.size) { index -> yOf(points[index].second) }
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
            }
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 52.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                listOf(0, 6, 12, 18, 24).forEach { hour ->
                    Text(
                        text = WeatherFormat.hourShort(context, hour),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DayHoursList(
    hours: List<HourlyPoint>,
    settings: Settings,
    zone: ZoneId,
) {
    val context = LocalContext.current
    Column {
        hours.forEachIndexed { index, hour ->
            val probability =
                hour.precipProbabilityPercent?.let {
                    stringResource(R.string.precipitation_short, it)
                } ?: "—"
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = WeatherFormat.hourShort(context, hour.time, zone),
                        modifier = Modifier.width(46.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    WeatherIcon(
                        condition = hour.condition,
                        isDay = hour.isDay,
                        modifier = Modifier.size(24.dp),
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
                Text(
                    text =
                        stringResource(
                            R.string.days_hour_metrics,
                            stringResource(
                                R.string.feels_like,
                                WeatherFormat.temperatureShort(context, hour.feelsLikeC, settings.temperatureUnit),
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
            if (index != hours.lastIndex) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.10f))
            }
        }
    }
}

private data class DayDetail(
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

private fun buildDayDetail(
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

private data class LinearAxis(
    val min: Float,
    val max: Float,
)

private fun niceLinearAxis(
    min: Float,
    max: Float,
): LinearAxis {
    val center = ((min + max) / 2f).roundToInt().toFloat()
    val requiredStep = maxOf(max - center, center - min)
    val step = maxOf(1f, ceil(requiredStep - 0.001f))
    return LinearAxis(center - step, center + step)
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
