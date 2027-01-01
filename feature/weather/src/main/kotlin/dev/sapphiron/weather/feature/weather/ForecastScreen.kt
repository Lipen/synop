package dev.sapphiron.weather.feature.weather

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.sapphiron.weather.core.ui.WeatherFormat
import dev.sapphiron.weather.core.ui.WeatherIcon
import dev.sapphiron.weather.designsystem.SynopIcons
import dev.sapphiron.weather.designsystem.SynopPageHeader
import dev.sapphiron.weather.domain.model.DailyForecast
import dev.sapphiron.weather.domain.model.SeasonalDay
import dev.sapphiron.weather.domain.model.WeatherSnapshot
import dev.sapphiron.weather.domain.settings.PrecipUnit
import dev.sapphiron.weather.domain.settings.Settings
import dev.sapphiron.weather.domain.settings.TemperatureUnit
import dev.sapphiron.weather.domain.settings.ThemeMode
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

@Composable
fun ForecastRoute(
    onOpenDay: (LocalDate) -> Unit = {},
    onBack: () -> Unit = {},
    viewModel: WeatherViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ForecastScreen(state = state, onRefresh = viewModel::refresh, onOpenDay = onOpenDay, onBack = onBack)
}

@Composable
fun ForecastScreen(
    state: WeatherUiState,
    onRefresh: () -> Unit,
    onOpenDay: (LocalDate) -> Unit = {},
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
                ForecastContent(
                    state = state,
                    snapshot = snapshot,
                    onOpenDay = onOpenDay,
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
private fun ForecastContent(
    state: WeatherUiState,
    snapshot: WeatherSnapshot,
    onOpenDay: (LocalDate) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val settings = state.settings
    val zone =
        remember(state.location?.timezone) {
            runCatching { ZoneId.of(state.location?.timezone ?: "Europe/Moscow") }
                .getOrDefault(ZoneId.of("Europe/Moscow"))
        }
    val today =
        remember(snapshot.fetchedAt, zone) {
            LocalDate.now(zone)
        }
    val days =
        remember(snapshot.daily, today) {
            snapshot.daily
                .filter { !it.date.isBefore(today) }
                .ifEmpty { snapshot.daily }
                .take(15)
        }
    if (days.isEmpty()) {
        return
    }
    val seasonalData =
        remember(snapshot.seasonal, today) {
            snapshot.seasonal.filter { !it.date.isBefore(today) }.sortedBy { it.date }
        }
    val seasonalTail =
        remember(days, seasonalData) {
            val dailyDates = days.map { it.date }.toSet()
            seasonalData.filter { it.date !in dailyDates }
        }
    val rangeOptions =
        buildList {
            add(7 to R.string.forecast_week)
            add(15 to R.string.forecast_full)
            if (seasonalTail.isNotEmpty()) {
                add(30 to R.string.forecast_30)
            }
        }
    var selectedRange by rememberSaveable { mutableStateOf(7) }
    val range = if (rangeOptions.any { it.first == selectedRange }) selectedRange else 15
    val points = remember(days, seasonalData, range) { forecastPoints(days, seasonalData, range) }
    val locationName =
        if (state.location?.id == "current") {
            state.location?.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.current_location)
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
        SynopPageHeader(
            title = stringResource(R.string.forecast_title),
            subtitle = locationName.takeIf { it.isNotEmpty() },
            onBack = onBack,
        )
        ForecastRangeToggle(
            selected = range,
            options = rangeOptions,
            onChange = { selectedRange = it },
        )
        ForecastTemperatureChart(points = points, settings = settings)
        ForecastPrecipitationChart(points = points, settings = settings)
        ForecastDayList(
            days = days,
            today = today,
            zone = zone,
            settings = settings,
            onOpenDay = onOpenDay,
        )
        if (range == 30 && seasonalTail.isNotEmpty()) {
            val tail = seasonalTail.take((30 - days.size).coerceAtLeast(0))
            if (tail.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.forecast_seasonal_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                ForecastSeasonalList(
                    days = tail,
                    today = today,
                    zone = zone,
                    settings = settings,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

private data class ForecastPoint(
    val date: LocalDate,
    val tempMinC: Double,
    val tempMaxC: Double,
    val precipSumMm: Double,
)

private fun forecastPoints(
    days: List<DailyForecast>,
    seasonal: List<SeasonalDay>,
    range: Int,
): List<ForecastPoint> {
    if (range <= 15) {
        return days.take(range).map { ForecastPoint(it.date, it.tempMinC, it.tempMaxC, it.precipSumMm) }
    }
    val byDate = linkedMapOf<LocalDate, ForecastPoint>()
    days.take(15).forEach { byDate[it.date] = ForecastPoint(it.date, it.tempMinC, it.tempMaxC, it.precipSumMm) }
    seasonal.forEach {
        byDate.putIfAbsent(it.date, ForecastPoint(it.date, it.tempMinC, it.tempMaxC, it.precipSumMm))
    }
    return byDate.values.sortedBy { it.date }.take(range)
}

@Composable
private fun ForecastRangeToggle(
    selected: Int,
    options: List<Pair<Int, Int>>,
    onChange: (Int) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
        modifier = Modifier.fillMaxWidth().height(48.dp),
    ) {
        Row(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(50))) {
            options.forEach { (range, labelRes) ->
                val isSelected = selected == range
                val containerColor by animateColorAsState(
                    targetValue =
                        if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.Transparent
                        },
                    label = "forecastRangeContainer",
                )
                val contentColor by animateColorAsState(
                    targetValue =
                        if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    label = "forecastRangeContent",
                )
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(containerColor)
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { onChange(range) },
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = contentColor,
                    )
                }
            }
        }
    }
}

private val ChartHeight: Dp = 136.dp
private val ChartTopPadding: Dp = 8.dp
private val ChartLabelZone: Dp = 20.dp
private val PlotHeight: Dp = ChartHeight - ChartTopPadding - ChartLabelZone

private fun temperatureDisplay(
    celsius: Double,
    unit: TemperatureUnit,
): Float = if (unit == TemperatureUnit.FAHRENHEIT) (celsius * 9.0 / 5.0 + 32.0).toFloat() else celsius.toFloat()

private fun dayTickIndices(size: Int): List<Int> {
    if (size <= 1) {
        return listOf(0)
    }
    if (size <= 7) {
        return (0 until size).toList()
    }
    val step =
        when {
            size <= 10 -> 2
            size <= 15 -> 3
            else -> 5
        }
    val ticks = (0 until size step step).toMutableList()
    val last = size - 1
    if (last - ticks.last() >= step) {
        ticks.add(last)
    }
    return ticks
}

private data class DayAxisLabels(
    val ticks: List<Int>,
    val layouts: List<TextLayoutResult>,
)

@Composable
private fun rememberDayAxisLabels(
    points: List<ForecastPoint>,
    context: android.content.Context,
): DayAxisLabels {
    val textMeasurer = rememberTextMeasurer()
    val style =
        TextStyle(
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = MaterialTheme.typography.labelSmall.fontSize,
        )
    val ticks = remember(points) { dayTickIndices(points.size) }
    val layouts =
        remember(ticks, points, style, textMeasurer) {
            ticks.map { index ->
                textMeasurer.measure(
                    text = AnnotatedString(WeatherFormat.dateShort(context, points[index].date)),
                    style = style,
                    maxLines = 1,
                )
            }
        }
    return DayAxisLabels(ticks, layouts)
}

@Composable
private fun ForecastTemperatureChart(
    points: List<ForecastPoint>,
    settings: Settings,
) {
    val context = LocalContext.current
    val unit = settings.temperatureUnit
    val axis =
        remember(points, unit) {
            niceTemperatureAxis(
                points.minOf { it.tempMinC }.toFloat(),
                points.maxOf { it.tempMaxC }.toFloat(),
                unit,
            )
        }
    val axisMin = temperatureDisplay(axis.minC.toDouble(), unit)
    val axisMax = temperatureDisplay(axis.maxC.toDouble(), unit)
    val minLabel = WeatherFormat.temperatureShort(context, points.minOf { it.tempMinC }, unit)
    val maxLabel = WeatherFormat.temperatureShort(context, points.maxOf { it.tempMaxC }, unit)
    val title = stringResource(R.string.forecast_temperature_chart)
    val description = stringResource(R.string.forecast_temp_a11y, title, minLabel, maxLabel)
    val axisLabels = rememberDayAxisLabels(points, context)
    val barColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    ForecastChartCard(
        title = title,
        yLabels =
            listOf(
                WeatherFormat.temperatureTick(context, axis.maxC.toDouble(), unit),
                WeatherFormat.temperatureTick(context, ((axis.minC + axis.maxC) / 2f).toDouble(), unit),
                WeatherFormat.temperatureTick(context, axis.minC.toDouble(), unit),
            ),
        description = description,
    ) { canvasWidth, top, bottom ->
        val span = (axisMax - axisMin).coerceAtLeast(0.001f)

        fun yOf(value: Float): Float = top + (1f - ((value - axisMin) / span).coerceIn(0f, 1f)) * (bottom - top)
        drawGridLines(gridColor, top, bottom)
        val slot = canvasWidth / points.size
        val barWidth = minOf(12.dp.toPx(), slot * 0.45f).coerceAtLeast(2.dp.toPx())
        points.forEachIndexed { index, day ->
            val x = slot * (index + 0.5f)
            val high = yOf(temperatureDisplay(day.tempMaxC, unit))
            val low = yOf(temperatureDisplay(day.tempMinC, unit))
            drawLine(
                color = barColor.copy(alpha = 0.6f),
                start = Offset(x, high),
                end = Offset(x, low),
                strokeWidth = barWidth,
                cap = StrokeCap.Round,
            )
            drawCircle(color = barColor, radius = barWidth * 0.62f, center = Offset(x, high))
        }
        drawDayTickLabels(axisLabels, points.size, canvasWidth, bottom)
    }
}

@Composable
private fun ForecastPrecipitationChart(
    points: List<ForecastPoint>,
    settings: Settings,
) {
    val context = LocalContext.current
    val unit = settings.precipUnit
    val tickFactor = if (unit == PrecipUnit.INCH) 25.4f else 1f
    val values =
        remember(points, unit) {
            points.map { day ->
                if (unit == PrecipUnit.INCH) day.precipSumMm.toFloat() / 25.4f else day.precipSumMm.toFloat()
            }
        }
    val axisMax = remember(values) { nicePrecipitationAxisMax(values.max()) }
    val title =
        stringResource(
            R.string.forecast_precipitation_chart,
            WeatherFormat.precipitationUnit(context, unit),
        )
    val maxLabel =
        WeatherFormat.precipitation(context, points.maxOf { it.precipSumMm }, unit)
    val description = stringResource(R.string.forecast_precip_a11y, title, maxLabel)
    val axisLabels = rememberDayAxisLabels(points, context)
    val barColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    ForecastChartCard(
        title = title,
        yLabels =
            listOf(
                WeatherFormat.precipitationTick(context, (axisMax * tickFactor).toDouble(), unit),
                WeatherFormat.precipitationTick(context, (axisMax * tickFactor / 2f).toDouble(), unit),
                WeatherFormat.precipitationTick(context, 0.0, unit),
            ),
        description = description,
    ) { canvasWidth, top, bottom ->
        fun yOf(value: Float): Float =
            top + (1f - (value / axisMax.coerceAtLeast(0.001f)).coerceIn(0f, 1f)) * (bottom - top)
        drawGridLines(gridColor, top, bottom)
        val slot = canvasWidth / points.size
        val barWidth = minOf(12.dp.toPx(), slot * 0.45f).coerceAtLeast(2.dp.toPx())
        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
        points.forEachIndexed { index, _ ->
            val value = values[index]
            val barTop = yOf(value)
            if (bottom - barTop > 1f) {
                drawRoundRect(
                    color = barColor.copy(alpha = 0.6f),
                    topLeft = Offset(slot * (index + 0.5f) - barWidth / 2f, barTop),
                    size = Size(barWidth, bottom - barTop),
                    cornerRadius = radius,
                )
            }
        }
        drawDayTickLabels(axisLabels, points.size, canvasWidth, bottom)
    }
}

@Composable
private fun ForecastChartCard(
    title: String,
    yLabels: List<String>,
    description: String,
    draw: DrawScope.(canvasWidth: Float, top: Float, bottom: Float) -> Unit,
) {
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
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.width(42.dp).padding(top = ChartTopPadding).height(PlotHeight),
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
                            .height(ChartHeight)
                            .semantics { contentDescription = description },
                ) {
                    val top = ChartTopPadding.toPx()
                    val bottom = size.height - ChartLabelZone.toPx()
                    draw(size.width, top, bottom)
                }
            }
        }
    }
}

private fun DrawScope.drawGridLines(
    color: Color,
    top: Float,
    bottom: Float,
) {
    listOf(0f, 0.5f, 1f).forEach { fraction ->
        val y = top + fraction * (bottom - top)
        drawLine(
            color = color,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.dp.toPx(),
        )
    }
}

private fun DrawScope.drawDayTickLabels(
    labels: DayAxisLabels,
    dayCount: Int,
    canvasWidth: Float,
    bottom: Float,
) {
    if (labels.ticks.isEmpty() || dayCount <= 0) {
        return
    }
    val slot = canvasWidth / dayCount
    labels.ticks.forEachIndexed { position, index ->
        val layout = labels.layouts[position]
        val centerX = slot * (index + 0.5f)
        val x = (centerX - layout.size.width / 2f).coerceIn(0f, (size.width - layout.size.width).coerceAtLeast(0f))
        drawText(textLayoutResult = layout, topLeft = Offset(x, bottom + 6.dp.toPx()))
    }
}

@Composable
private fun ForecastDayList(
    days: List<DailyForecast>,
    today: LocalDate,
    zone: ZoneId,
    settings: Settings,
    onOpenDay: (LocalDate) -> Unit,
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            days.forEachIndexed { index, day ->
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { onOpenDay(day.date) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        WeatherIcon(
                            condition = day.condition,
                            isDay = true,
                            modifier = Modifier.size(28.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = WeatherFormat.dayLabel(context, day.date, today, zone, fullWeekday = false),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = WeatherFormat.dateShort(context, day.date),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = WeatherFormat.condition(context, day.condition),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text =
                                    WeatherFormat.temperatureShort(
                                        context,
                                        day.tempMaxC,
                                        settings.temperatureUnit,
                                    ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text =
                                    WeatherFormat.temperatureShort(
                                        context,
                                        day.tempMinC,
                                        settings.temperatureUnit,
                                    ),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = SynopIcons.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(
                        modifier = Modifier.padding(start = 38.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        val probability =
                            day.precipProbabilityMax?.let {
                                stringResource(R.string.precipitation_short, it)
                            }
                        val precipitation =
                            WeatherFormat.precipitation(context, day.precipSumMm, settings.precipUnit)
                        val precipHours =
                            day.precipHours?.takeIf { it >= 1.0 }?.let {
                                stringResource(R.string.forecast_precip_hours, it.roundToInt())
                            }
                        ForecastMetaLine(
                            label = stringResource(R.string.detail_precipitation),
                            value = listOfNotNull(probability, precipitation, precipHours).joinToString(" · "),
                        )
                        val feelsMinC = day.feelsLikeMinC
                        val feelsMaxC = day.feelsLikeMaxC
                        if (feelsMinC != null && feelsMaxC != null) {
                            ForecastMetaLine(
                                label = stringResource(R.string.detail_feels),
                                value =
                                    stringResource(
                                        R.string.forecast_feels_range,
                                        WeatherFormat.temperatureShort(context, feelsMinC, settings.temperatureUnit),
                                        WeatherFormat.temperatureShort(context, feelsMaxC, settings.temperatureUnit),
                                    ),
                            )
                        }
                        ForecastMetaLine(
                            label = stringResource(R.string.detail_wind),
                            value =
                                stringResource(
                                    R.string.forecast_wind_value,
                                    WeatherFormat.windDirection(context, day.windDirDeg),
                                    WeatherFormat.wind(context, day.windMaxMs, settings.windUnit),
                                    WeatherFormat.wind(context, day.windGustMaxMs, settings.windUnit),
                                ),
                        )
                        day.uvIndexMax?.let { uv ->
                            ForecastMetaLine(
                                label = stringResource(R.string.uv_index),
                                value =
                                    stringResource(
                                        R.string.forecast_uv_value,
                                        uvValue(uv),
                                        stringResource(uvLevel(uv).labelRes()),
                                    ),
                            )
                        }
                    }
                }
                if (index != days.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ForecastMetaLine(
    label: String,
    value: String,
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            modifier = Modifier.width(92.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ForecastSeasonalList(
    days: List<SeasonalDay>,
    today: LocalDate,
    zone: ZoneId,
    settings: Settings,
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            days.forEachIndexed { index, day ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = WeatherFormat.dayLabel(context, day.date, today, zone, fullWeekday = false),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = WeatherFormat.dateShort(context, day.date),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text =
                                stringResource(
                                    R.string.forecast_seasonal_precip,
                                    WeatherFormat.precipitation(context, day.precipSumMm, settings.precipUnit),
                                ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text =
                                WeatherFormat.temperatureShort(
                                    context,
                                    day.tempMaxC,
                                    settings.temperatureUnit,
                                ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text =
                                WeatherFormat.temperatureShort(
                                    context,
                                    day.tempMinC,
                                    settings.temperatureUnit,
                                ),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (index != days.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
                    )
                }
            }
        }
    }
}
