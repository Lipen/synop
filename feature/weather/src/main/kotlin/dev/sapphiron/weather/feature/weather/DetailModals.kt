package dev.sapphiron.weather.feature.weather

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sapphiron.weather.core.ui.WeatherFormat
import dev.sapphiron.weather.designsystem.LocalSynopChartColors
import dev.sapphiron.weather.domain.model.CurrentWeather
import dev.sapphiron.weather.domain.model.DailyForecast
import dev.sapphiron.weather.domain.model.HourlyPoint
import dev.sapphiron.weather.domain.model.WeatherSnapshot
import dev.sapphiron.weather.domain.settings.Settings
import dev.sapphiron.weather.domain.settings.TemperatureUnit
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DetailsModalSheet(
    kind: DetailIconKind,
    state: WeatherUiState,
    onDismiss: () -> Unit,
) {
    val snapshot = state.snapshot ?: return
    val context = LocalContext.current
    val settings = state.settings
    val zone =
        remember(state.location?.timezone) {
            runCatching { ZoneId.of(state.location?.timezone ?: "Europe/Moscow") }
                .getOrDefault(ZoneId.of("Europe/Moscow"))
        }
    val current = snapshot.current
    val anchor = current.time
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val density = LocalDensity.current
    val maxHeight =
        with(density) {
            (
                LocalWindowInfo.current.containerSize.height
                    .toDp() * 0.92f
            )
        }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ModalHeader(kind = kind, place = state.location?.name.orEmpty())
            when (kind) {
                DetailIconKind.WIND -> WindDetail(context, snapshot, settings, zone, current, anchor)
                DetailIconKind.PRESSURE -> PressureDetail(context, snapshot, settings, zone, current, anchor)
                DetailIconKind.FEELS -> FeelsDetail(context, snapshot, settings, zone, current, anchor)
                DetailIconKind.HUMIDITY -> HumidityDetail(context, snapshot, settings, zone, current, anchor)
                DetailIconKind.CLOUD -> CloudDetail(context, snapshot, settings, zone, current, anchor)
                DetailIconKind.PRECIPITATION -> PrecipitationDetail(context, snapshot, settings, zone, current, anchor)
                DetailIconKind.UV -> UvDetail(context, snapshot, settings, zone, current, anchor)
                DetailIconKind.SUN -> SunDetail(context, snapshot, settings, zone, current, anchor)
            }
        }
    }
}

@Composable
private fun ModalHeader(
    kind: DetailIconKind,
    place: String,
) {
    val title =
        stringResource(
            when (kind) {
                DetailIconKind.WIND -> R.string.detail_wind
                DetailIconKind.PRESSURE -> R.string.detail_pressure
                DetailIconKind.FEELS -> R.string.detail_feels
                DetailIconKind.HUMIDITY -> R.string.detail_humidity
                DetailIconKind.CLOUD -> R.string.detail_cloud
                DetailIconKind.PRECIPITATION -> R.string.detail_precipitation
                DetailIconKind.UV -> R.string.uv_index
                DetailIconKind.SUN -> R.string.detail_sun
            },
        )
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailIcon(kind, Modifier.size(28.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            if (place.isNotBlank()) {
                Text(
                    text = place,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ModalCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
}

private fun Modifier.hourScrub(
    count: Int,
    onSelect: (Int) -> Unit,
): Modifier =
    pointerInput(count) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val width = size.width.toFloat()
            if (width <= 0f) return@awaitEachGesture
            onSelect(hourIndexAtFraction(down.position.x / width, count))
            down.consume()
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                onSelect(hourIndexAtFraction(change.position.x / width, count))
                change.consume()
            }
        }
    }

private fun hourLabel(
    context: android.content.Context,
    time: Instant,
    zone: ZoneId,
    today: LocalDate,
): String {
    val date = time.atZone(zone).toLocalDate()
    val hour = WeatherFormat.hourShort(context, time, zone)
    return if (date == today) {
        hour
    } else {
        "${WeatherFormat.dayLabel(context, date, today, zone, fullWeekday = false)}, $hour"
    }
}

private fun windLevelRes(level: WindLevel): Int =
    when (level) {
        WindLevel.CALM -> R.string.wind_level_calm
        WindLevel.LIGHT -> R.string.wind_level_light
        WindLevel.MODERATE -> R.string.wind_level_moderate
        WindLevel.STRONG -> R.string.wind_level_strong
    }

private fun pressureTrendRes(trend: PressureTrend): Int =
    when (trend) {
        PressureTrend.RISING -> R.string.pressure_rising
        PressureTrend.FALLING -> R.string.pressure_falling
        PressureTrend.STEADY -> R.string.pressure_steady
    }

private fun pressureTrendGlyph(trend: PressureTrend): String =
    when (trend) {
        PressureTrend.RISING -> "↑"
        PressureTrend.FALLING -> "↓"
        PressureTrend.STEADY -> "→"
    }

@Composable
private fun SelectedHourCaption(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.semantics { contentDescription = text },
    )
}

@Composable
private fun WindDetail(
    context: android.content.Context,
    snapshot: WeatherSnapshot,
    settings: Settings,
    zone: ZoneId,
    current: CurrentWeather,
    anchor: Instant,
) {
    val hours = remember(snapshot.hourly, anchor) { nextHours(snapshot.hourly, anchor, 12) }
    var selectedIndex by remember(hours.firstOrNull()?.time, hours.size) { mutableIntStateOf(0) }
    val safeIndex = selectedIndex.coerceIn(0, (hours.size - 1).coerceAtLeast(0))
    val selected = hours.getOrNull(safeIndex)
    val windMs = selected?.windMs ?: current.windMs
    val gustMs = selected?.windGustMs ?: current.windGustMs
    val dirDeg = selected?.windDirDeg ?: current.windDirDeg
    val windText = WeatherFormat.wind(context, windMs, settings.windUnit)
    val gustText = WeatherFormat.wind(context, gustMs, settings.windUnit)
    val directionText = WeatherFormat.windDirection(context, dirDeg)
    val levelLabel = stringResource(windLevelRes(windLevel(windMs)))
    val today = anchor.atZone(zone).toLocalDate()
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val outline = MaterialTheme.colorScheme.outline
    val compassDescription = stringResource(R.string.wind_compass_a11y, directionText, dirDeg)
    ModalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Canvas(
                modifier =
                    Modifier
                        .size(150.dp)
                        .semantics { contentDescription = compassDescription },
            ) {
                val radius = size.minDimension / 2f - 10.dp.toPx()
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    color = outline.copy(alpha = 0.25f),
                    radius = radius,
                    center = center,
                    style = Stroke(1.5.dp.toPx()),
                )
                for (i in 0 until 8) {
                    val angle = Math.toRadians(i * 45.0 - 90.0)
                    val inner = radius - if (i % 2 == 0) 10.dp.toPx() else 6.dp.toPx()
                    drawLine(
                        color = outline.copy(alpha = if (i % 2 == 0) 0.7f else 0.35f),
                        start =
                            Offset(
                                center.x + cos(angle).toFloat() * inner,
                                center.y + sin(angle).toFloat() * inner,
                            ),
                        end =
                            Offset(
                                center.x + cos(angle).toFloat() * radius,
                                center.y + sin(angle).toFloat() * radius,
                            ),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                rotate(degrees = dirDeg.toFloat(), pivot = center) {
                    val tip = Offset(center.x, center.y - radius + 18.dp.toPx())
                    drawLine(
                        color = primary,
                        start = Offset(center.x, center.y + 16.dp.toPx()),
                        end = tip,
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = primary,
                        start = tip,
                        end = Offset(tip.x - 8.dp.toPx(), tip.y + 12.dp.toPx()),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = primary,
                        start = tip,
                        end = Offset(tip.x + 8.dp.toPx(), tip.y + 12.dp.toPx()),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                drawCircle(color = primary, radius = 5.dp.toPx(), center = center)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = windText,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.wind_compass_caption, directionText, dirDeg),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = levelLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = primary,
                )
            }
        }
        MetricBar(
            label = stringResource(R.string.detail_wind),
            value = windText,
            fraction = (windMs / 30.0).toFloat().coerceIn(0f, 1f),
            color = primary,
        )
        MetricBar(
            label = stringResource(R.string.wind_gusts),
            value = gustText,
            fraction = (gustMs / 30.0).toFloat().coerceIn(0f, 1f),
            color = secondary,
        )
        if (gustMs > windMs * 1.3) {
            Text(
                text = stringResource(R.string.wind_gusts_high, gustText),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (hours.isNotEmpty()) {
        SectionTitle(stringResource(R.string.wind_next_hours))
        val selectedHoursText =
            selected?.let {
                "${hourLabel(
                    context,
                    it.time,
                    zone,
                    today,
                )} · ${WeatherFormat.wind(context, it.windMs, settings.windUnit)}"
            } ?: windText
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .semantics {
                        role = Role.Button
                        contentDescription = selectedHoursText
                    }.hourScrub(hours.size) { selectedIndex = it },
        ) {
            val count = hours.size
            val step = size.width / count
            val maxSpeed = max(1f, hours.maxOf { max(it.windMs, it.windGustMs) }.toFloat())
            val baseY = size.height - 16.dp.toPx()
            val maxBar = size.height - 46.dp.toPx()
            hours.forEachIndexed { index, hour ->
                val cx = step * index + step / 2f
                if (index == safeIndex) {
                    drawRoundRect(
                        color = primary.copy(alpha = 0.14f),
                        topLeft = Offset(step * index + 1.dp.toPx(), 0f),
                        size = Size(step - 2.dp.toPx(), size.height),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    )
                }
                val fraction = (hour.windMs.toFloat() / maxSpeed).coerceIn(0f, 1f)
                val barHeight = maxBar * fraction
                drawRoundRect(
                    color = if (index == safeIndex) primary else primary.copy(alpha = 0.55f),
                    topLeft = Offset(cx - step * 0.16f, baseY - barHeight),
                    size = Size(step * 0.32f, barHeight.coerceAtLeast(2.dp.toPx())),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                )
                val arrowBase = Offset(cx, 18.dp.toPx())
                rotate(degrees = hour.windDirDeg.toFloat(), pivot = arrowBase) {
                    drawLine(
                        color = if (index == safeIndex) primary else outline.copy(alpha = 0.7f),
                        start = Offset(cx, arrowBase.y + 8.dp.toPx()),
                        end = Offset(cx, arrowBase.y - 8.dp.toPx()),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
        SelectedHourCaption(selectedHoursText)
    }
}

@Composable
private fun MetricBar(
    label: String,
    value: String,
    fraction: Float,
    color: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(fraction.coerceIn(0f, 1f))
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(color),
            )
        }
    }
}

@Composable
private fun PressureDetail(
    context: android.content.Context,
    snapshot: WeatherSnapshot,
    settings: Settings,
    zone: ZoneId,
    current: CurrentWeather,
    anchor: Instant,
) {
    val allHours = snapshot.hourly
    var selectedIndex by remember(allHours.firstOrNull()?.time, allHours.size) {
        mutableIntStateOf(nearestHourIndex(allHours, current.time.toEpochMilli()) ?: 0)
    }
    val safeIndex = selectedIndex.coerceIn(0, (allHours.size - 1).coerceAtLeast(0))
    val selected = allHours.getOrNull(safeIndex)
    val today = anchor.atZone(zone).toLocalDate()
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
    val currentPressure = current.pressureHpa
    val bothUnits =
        stringResource(
            R.string.pressure_both,
            WeatherFormat.pressure(context, currentPressure, dev.sapphiron.weather.domain.settings.PressureUnit.MMHG),
            WeatherFormat.pressure(context, currentPressure, dev.sapphiron.weather.domain.settings.PressureUnit.HPA),
        )
    val surfaceColor = MaterialTheme.colorScheme.surface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val currentTrend = pressureTrend(allHours, currentPressure, current.time)
    val currentTrendText =
        stringResource(
            R.string.pressure_trend_value,
            "${pressureTrendGlyph(currentTrend)} ${stringResource(pressureTrendRes(currentTrend))}",
        )
    val gaugeDescription = "$bothUnits, $currentTrendText"
    ModalCard {
        Box(modifier = Modifier.fillMaxWidth().height(150.dp).semantics { contentDescription = gaugeDescription }) {
            Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                val center = Offset(size.width / 2f, size.height - 16.dp.toPx())
                val radius = minOf(size.width / 2f - 20.dp.toPx(), size.height - 28.dp.toPx())
                val rect = Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius)
                val stroke = 14.dp.toPx()
                drawArc(
                    color = track,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = rect.topLeft,
                    size = rect.size,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
                val fraction = pressureFraction(currentPressure)
                drawArc(
                    color = primary,
                    startAngle = 180f,
                    sweepAngle = 180f * fraction,
                    useCenter = false,
                    topLeft = rect.topLeft,
                    size = rect.size,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
                val angle = Math.toRadians((180f + 180f * fraction).toDouble())
                val marker =
                    Offset(
                        center.x + cos(angle).toFloat() * radius,
                        center.y + sin(angle).toFloat() * radius,
                    )
                drawCircle(color = primary, radius = 7.dp.toPx(), center = marker)
                drawCircle(color = surfaceColor, radius = 3.dp.toPx(), center = marker)
            }
        }
        Text(
            text = bothUnits,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Text(
            text = currentTrendText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
    }
    if (allHours.isNotEmpty()) {
        SectionTitle(stringResource(R.string.pressure_chart))
        val rangeMin = allHours.minOf { it.pressureHpa }.toFloat()
        val rangeMax = allHours.maxOf { it.pressureHpa }.toFloat()
        val selectedPressure = selected?.pressureHpa ?: currentPressure
        val selectedTrend = pressureTrend(allHours, selectedPressure, selected?.time ?: current.time)
        val selectedText =
            stringResource(
                R.string.pressure_selected,
                selected?.let { hourLabel(context, it.time, zone, today) } ?: stringResource(R.string.now),
                WeatherFormat.pressure(context, selectedPressure, settings.pressureUnit),
                "${pressureTrendGlyph(selectedTrend)} ${stringResource(pressureTrendRes(selectedTrend))}",
            )
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .semantics {
                        role = Role.Button
                        contentDescription = selectedText
                    }.hourScrub(allHours.size) { selectedIndex = it },
        ) {
            val span = (rangeMax - rangeMin).coerceAtLeast(2f)
            val top = 10.dp.toPx()
            val bottom = size.height - 10.dp.toPx()
            val count = allHours.size
            val step = if (count > 1) size.width / (count - 1) else 0f
            val path = Path()
            allHours.forEachIndexed { index, hour ->
                val x = if (count > 1) step * index else size.width / 2f
                val y = bottom - ((hour.pressureHpa.toFloat() - rangeMin) / span) * (bottom - top)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path,
                color = primary,
                style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            val sx = if (count > 1) step * safeIndex else size.width / 2f
            val sy = bottom - ((selectedPressure.toFloat() - rangeMin) / span) * (bottom - top)
            drawLine(
                color = mutedColor.copy(alpha = 0.35f),
                start = Offset(sx, top),
                end = Offset(sx, bottom),
                strokeWidth = 1.dp.toPx(),
            )
            drawCircle(color = primary, radius = 5.dp.toPx(), center = Offset(sx, sy.coerceIn(top, bottom)))
        }
        SelectedHourCaption(selectedText)
    }
}

@Composable
private fun FeelsDetail(
    context: android.content.Context,
    snapshot: WeatherSnapshot,
    settings: Settings,
    zone: ZoneId,
    current: CurrentWeather,
    anchor: Instant,
) {
    val hours = remember(snapshot.hourly, anchor) { hoursAround(snapshot.hourly, anchor) }
    var selectedIndex by remember(hours.firstOrNull()?.time, hours.size) {
        mutableIntStateOf(nearestHourIndex(hours, current.time.toEpochMilli()) ?: 0)
    }
    val safeIndex = selectedIndex.coerceIn(0, (hours.size - 1).coerceAtLeast(0))
    val selected = hours.getOrNull(safeIndex)
    val actualC = selected?.temperatureC ?: current.temperatureC
    val feelsC = selected?.feelsLikeC ?: current.feelsLikeC
    val windMs = selected?.windMs ?: current.windMs
    val humidity = selected?.humidityPercent ?: current.humidityPercent
    val today = anchor.atZone(zone).toLocalDate()
    val allTemps = hours.flatMap { listOf(it.temperatureC, it.feelsLikeC) } + listOf(actualC, feelsC)
    val minC = (allTemps.minOrNull() ?: actualC) - 2.0
    val maxC = (allTemps.maxOrNull() ?: feelsC) + 2.0
    val span = (maxC - minC).coerceAtLeast(1.0)
    val actualFraction = ((actualC - minC) / span).toFloat().coerceIn(0.02f, 0.98f)
    val feelsFraction = ((feelsC - minC) / span).toFloat().coerceIn(0.02f, 0.98f)
    val actualText = WeatherFormat.temperatureShort(context, actualC, settings.temperatureUnit, signed = true)
    val feelsText = WeatherFormat.temperatureShort(context, feelsC, settings.temperatureUnit, signed = true)
    val diffC = feelsC - actualC
    val diffValue =
        when (settings.temperatureUnit) {
            TemperatureUnit.CELSIUS -> diffC
            TemperatureUnit.FAHRENHEIT -> diffC * 9.0 / 5.0
        }.roundToInt()
    val diffText = if (diffValue > 0) "+$diffValue°" else "$diffValue°"
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    ModalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom,
        ) {
            Thermometer(
                label = stringResource(R.string.feels_actual),
                valueText = actualText,
                fraction = actualFraction,
                color = primary,
            )
            Thermometer(
                label = stringResource(R.string.detail_feels),
                valueText = feelsText,
                fraction = feelsFraction,
                color = tertiary,
            )
        }
        Text(
            text = stringResource(R.string.feels_difference, diffText),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
    }
    SectionTitle(stringResource(R.string.detail_section_why))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FactorChip(
            text = stringResource(R.string.detail_wind) + " " + WeatherFormat.wind(context, windMs, settings.windUnit),
            modifier = Modifier.weight(1f),
        )
        FactorChip(
            text = stringResource(R.string.detail_humidity) + " $humidity%",
            modifier = Modifier.weight(1f),
        )
    }
    if (hours.isNotEmpty()) {
        SectionTitle(stringResource(R.string.feels_chart))
        val selectedText =
            stringResource(
                R.string.feels_selected,
                selected?.let { hourLabel(context, it.time, zone, today) } ?: stringResource(R.string.now),
                WeatherFormat.temperatureShort(context, actualC, settings.temperatureUnit, signed = true),
                WeatherFormat.temperatureShort(context, feelsC, settings.temperatureUnit, signed = true),
            )
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .semantics {
                        role = Role.Button
                        contentDescription = selectedText
                    }.hourScrub(hours.size) { selectedIndex = it },
        ) {
            val top = 10.dp.toPx()
            val bottom = size.height - 10.dp.toPx()
            val count = hours.size
            val step = if (count > 1) size.width / (count - 1) else 0f

            fun yOf(value: Double): Float = bottom - ((value - minC) / span).toFloat().coerceIn(0f, 1f) * (bottom - top)
            val tempPath = Path()
            val feelsPath = Path()
            hours.forEachIndexed { index, hour ->
                val x = if (count > 1) step * index else size.width / 2f
                val y1 = yOf(hour.temperatureC)
                val y2 = yOf(hour.feelsLikeC)
                if (index == 0) {
                    tempPath.moveTo(x, y1)
                    feelsPath.moveTo(x, y2)
                } else {
                    tempPath.lineTo(x, y1)
                    feelsPath.lineTo(x, y2)
                }
            }
            drawPath(
                tempPath,
                color = primary,
                style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawPath(
                feelsPath,
                color = tertiary,
                style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            val sx = if (count > 1) step * safeIndex else size.width / 2f
            drawLine(
                color = mutedColor.copy(alpha = 0.35f),
                start = Offset(sx, top),
                end = Offset(sx, bottom),
                strokeWidth = 1.dp.toPx(),
            )
            drawCircle(color = primary, radius = 4.5.dp.toPx(), center = Offset(sx, yOf(actualC)))
            drawCircle(color = tertiary, radius = 4.5.dp.toPx(), center = Offset(sx, yOf(feelsC)))
        }
        SelectedHourCaption(selectedText)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendDot(stringResource(R.string.feels_actual), primary)
            LegendDot(stringResource(R.string.detail_feels), tertiary)
        }
    }
}

@Composable
private fun Thermometer(
    label: String,
    valueText: String,
    fraction: Float,
    color: Color,
) {
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Canvas(
            modifier =
                Modifier
                    .size(width = 58.dp, height = 150.dp)
                    .semantics { contentDescription = "$label $valueText" },
        ) {
            val tubeWidth = 16.dp.toPx()
            val bulbRadius = 18.dp.toPx()
            val top = 6.dp.toPx()
            val bulbCenter = Offset(size.width / 2f, size.height - bulbRadius)
            val trackColor = onSurfaceColor.copy(alpha = 0.1f)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(size.width / 2f - tubeWidth / 2f, top),
                size = Size(tubeWidth, size.height - bulbRadius * 1.5f),
                cornerRadius = CornerRadius(tubeWidth / 2f, tubeWidth / 2f),
            )
            drawCircle(color = trackColor, radius = bulbRadius, center = bulbCenter)
            val fillBottom = size.height - 2.dp.toPx()
            val fillTop = top + 4.dp.toPx() + (1f - fraction.coerceIn(0f, 1f)) * (fillBottom - top - 2 * bulbRadius)
            drawRoundRect(
                color = color,
                topLeft = Offset(size.width / 2f - tubeWidth / 2f + 4.dp.toPx(), fillTop),
                size = Size(tubeWidth - 8.dp.toPx(), fillBottom - fillTop),
                cornerRadius = CornerRadius(tubeWidth / 2f, tubeWidth / 2f),
            )
            drawCircle(color = color, radius = bulbRadius - 4.dp.toPx(), center = bulbCenter)
        }
        Text(valueText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun FactorChip(
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun LegendDot(
    label: String,
    color: Color,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HumidityDetail(
    context: android.content.Context,
    snapshot: WeatherSnapshot,
    settings: Settings,
    zone: ZoneId,
    current: CurrentWeather,
    anchor: Instant,
) {
    val hours = remember(snapshot.hourly, anchor) { hoursAround(snapshot.hourly, anchor) }
    var selectedIndex by remember(hours.firstOrNull()?.time, hours.size) {
        mutableIntStateOf(nearestHourIndex(hours, current.time.toEpochMilli()) ?: 0)
    }
    val safeIndex = selectedIndex.coerceIn(0, (hours.size - 1).coerceAtLeast(0))
    val selected = hours.getOrNull(safeIndex)
    val humidity = selected?.humidityPercent ?: current.humidityPercent
    val dewC = selected?.dewPointC ?: current.dewPointC
    val today = anchor.atZone(zone).toLocalDate()
    val zoneLabel =
        stringResource(
            when (comfortZone(dewC)) {
                ComfortZone.DRY -> R.string.humidity_zone_dry
                ComfortZone.COMFORTABLE -> R.string.humidity_zone_comfortable
                ComfortZone.HUMID -> R.string.humidity_zone_humid
                ComfortZone.STUFFY -> R.string.humidity_zone_stuffy
            },
        )
    val dropColor = LocalSynopChartColors.current.precipitation
    val primary = MaterialTheme.colorScheme.primary
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    ModalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(width = 120.dp, height = 160.dp)
                        .semantics { contentDescription = "$humidity%, $zoneLabel" },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(width = 120.dp, height = 160.dp)) {
                    val w = size.width
                    val h = size.height
                    val drop =
                        Path().apply {
                            moveTo(w * 0.5f, h * 0.06f)
                            cubicTo(w * 0.76f, h * 0.34f, w * 0.88f, h * 0.55f, w * 0.82f, h * 0.74f)
                            cubicTo(w * 0.76f, h * 0.92f, w * 0.62f, h * 0.96f, w * 0.5f, h * 0.96f)
                            cubicTo(w * 0.38f, h * 0.96f, w * 0.24f, h * 0.92f, w * 0.18f, h * 0.74f)
                            cubicTo(w * 0.12f, h * 0.55f, w * 0.24f, h * 0.34f, w * 0.5f, h * 0.06f)
                            close()
                        }
                    drawPath(drop, color = dropColor.copy(alpha = 0.16f))
                    clipPath(drop) {
                        val fillH = h * humidityFraction(humidity)
                        drawRect(
                            color = dropColor.copy(alpha = 0.62f),
                            topLeft = Offset(0f, h - fillH),
                            size = Size(w, fillH),
                        )
                    }
                    drawPath(drop, color = dropColor, style = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round))
                }
                Text(
                    text = "$humidity%",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text =
                        stringResource(
                            R.string.detail_humidity_supporting,
                            WeatherFormat.temperature(context, dewC, settings.temperatureUnit),
                        ),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.humidity_zone, zoneLabel),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    if (hours.isNotEmpty()) {
        SectionTitle(stringResource(R.string.humidity_chart))
        val selectedText =
            stringResource(
                R.string.humidity_selected,
                selected?.let { hourLabel(context, it.time, zone, today) } ?: stringResource(R.string.now),
                humidity,
                WeatherFormat.temperature(context, dewC, settings.temperatureUnit),
            )
        val minHumidity = hours.minOf { it.humidityPercent }.toFloat().coerceAtMost(100f)
        val chartMin = (minHumidity - 5f).coerceAtLeast(0f)
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .semantics {
                        role = Role.Button
                        contentDescription = selectedText
                    }.hourScrub(hours.size) { selectedIndex = it },
        ) {
            val top = 10.dp.toPx()
            val bottom = size.height - 10.dp.toPx()
            val count = hours.size
            val step = if (count > 1) size.width / (count - 1) else 0f

            fun yOf(value: Int): Float =
                bottom -
                    ((value.toFloat() - chartMin) / (100f - chartMin).coerceAtLeast(1f)).coerceIn(0f, 1f) *
                    (bottom - top)
            val path = Path()
            hours.forEachIndexed { index, hour ->
                val x = if (count > 1) step * index else size.width / 2f
                val y = yOf(hour.humidityPercent)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path,
                color = dropColor,
                style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            val sx = if (count > 1) step * safeIndex else size.width / 2f
            val sy = yOf(humidity)
            drawLine(
                color = mutedColor.copy(alpha = 0.35f),
                start = Offset(sx, top),
                end = Offset(sx, bottom),
                strokeWidth = 1.dp.toPx(),
            )
            drawCircle(color = dropColor, radius = 5.dp.toPx(), center = Offset(sx, sy))
        }
        SelectedHourCaption(selectedText)
    }
}

@Composable
private fun CloudDetail(
    context: android.content.Context,
    snapshot: WeatherSnapshot,
    settings: Settings,
    zone: ZoneId,
    current: CurrentWeather,
    anchor: Instant,
) {
    val dayHours =
        remember(snapshot.hourly, anchor) {
            snapshot.hourly
                .filter { !it.time.isBefore(anchor) && it.time.isBefore(anchor.plus(Duration.ofHours(24))) }
                .take(24)
                .ifEmpty { snapshot.hourly.take(24) }
        }
    var selectedIndex by remember(dayHours.firstOrNull()?.time, dayHours.size) { mutableIntStateOf(0) }
    val safeIndex = selectedIndex.coerceIn(0, (dayHours.size - 1).coerceAtLeast(0))
    val selected = dayHours.getOrNull(safeIndex)
    val cloudPercent = selected?.cloudCoverPercent ?: current.cloudCoverPercent
    val isDay = selected?.isDay ?: current.isDay
    val condition = WeatherFormat.condition(context, selected?.condition ?: current.condition)
    val today = anchor.atZone(zone).toLocalDate()
    val primary = MaterialTheme.colorScheme.primary
    val variant = MaterialTheme.colorScheme.surfaceVariant
    ModalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(150.dp)
                        .semantics { contentDescription = "$condition, $cloudPercent%" },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(150.dp)) {
                    val radius = size.minDimension / 2f - 6.dp.toPx()
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(color = variant, radius = radius, center = center)
                    val cover = cloudFraction(cloudPercent)
                    val coverColor =
                        if (isDay) primary.copy(alpha = 0.55f) else primary.copy(alpha = 0.28f)
                    drawArc(
                        color = coverColor,
                        startAngle = -90f,
                        sweepAngle = 360f * cover,
                        useCenter = true,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2f, radius * 2f),
                    )
                    drawCircle(
                        color = primary.copy(alpha = 0.35f),
                        radius = radius,
                        center = center,
                        style = Stroke(1.5.dp.toPx()),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$cloudPercent%", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        condition,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
    if (dayHours.isNotEmpty()) {
        SectionTitle(stringResource(R.string.cloud_chart))
        val selectedText =
            stringResource(
                R.string.cloud_selected,
                selected?.let { hourLabel(context, it.time, zone, today) } ?: stringResource(R.string.now),
                cloudPercent,
            )
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .semantics {
                        role = Role.Button
                        contentDescription = selectedText
                    }.hourScrub(dayHours.size) { selectedIndex = it },
        ) {
            val count = dayHours.size
            val step = size.width / count
            val baseY = size.height - 8.dp.toPx()
            val maxBar = size.height - 18.dp.toPx()
            dayHours.forEachIndexed { index, hour ->
                val cx = step * index + step / 2f
                if (index == safeIndex) {
                    drawRoundRect(
                        color = primary.copy(alpha = 0.14f),
                        topLeft = Offset(step * index + 1.dp.toPx(), 0f),
                        size = Size(step - 2.dp.toPx(), size.height),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    )
                }
                val fraction = cloudFraction(hour.cloudCoverPercent)
                val barHeight = maxBar * fraction
                drawRoundRect(
                    color = if (index == safeIndex) primary else primary.copy(alpha = 0.45f),
                    topLeft = Offset(cx - step * 0.22f, baseY - barHeight),
                    size = Size(step * 0.44f, barHeight.coerceAtLeast(2.dp.toPx())),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )
            }
        }
        SelectedHourCaption(selectedText)
    }
}

@Composable
private fun PrecipitationDetail(
    context: android.content.Context,
    snapshot: WeatherSnapshot,
    settings: Settings,
    zone: ZoneId,
    current: CurrentWeather,
    anchor: Instant,
) {
    val hours = remember(snapshot.hourly, anchor) { nextHours(snapshot.hourly, anchor, 12) }
    var selectedIndex by remember(hours.firstOrNull()?.time, hours.size) { mutableIntStateOf(0) }
    val safeIndex = selectedIndex.coerceIn(0, (hours.size - 1).coerceAtLeast(0))
    val selected = hours.getOrNull(safeIndex)
    val today = anchor.atZone(zone).toLocalDate()
    val precipColor = LocalSynopChartColors.current.precipitation
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()
    val hasRain = hours.any { it.precipMm > 0.0 || (it.precipProbabilityPercent ?: 0) > 0 }
    val selectedText =
        selected?.let { hour ->
            val amount = WeatherFormat.precipitation(context, hour.precipMm, settings.precipUnit)
            val probability = hour.precipProbabilityPercent
            if (probability != null) {
                stringResource(R.string.precip_selected_chance, amount, probability)
            } else {
                stringResource(R.string.precip_selected_amount, amount)
            }
        } ?: stringResource(R.string.detail_no_data)
    if (hours.isNotEmpty()) {
        SectionTitle(stringResource(R.string.precip_next_hours))
        SelectedHourCaption(text = selectedText)
        if (hasRain) {
            val maxPrecip = remember(hours) { max(0.5f, hours.maxOf { it.precipMm }.toFloat()) }
            Canvas(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .semantics {
                            role = Role.Button
                            contentDescription = selectedText
                        }.hourScrub(hours.size) { selectedIndex = it },
            ) {
                val count = hours.size
                val step = size.width / count
                val baseline = size.height - 10.dp.toPx()
                val maxBar = size.height - 42.dp.toPx()
                hours.forEachIndexed { index, hour ->
                    val cx = step * index + step / 2f
                    if (index == safeIndex) {
                        drawRoundRect(
                            color = precipColor.copy(alpha = 0.14f),
                            topLeft = Offset(step * index + 1.dp.toPx(), 0f),
                            size = Size(step - 2.dp.toPx(), size.height),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                        )
                    }
                    val fraction = (hour.precipMm.toFloat() / maxPrecip).coerceIn(0f, 1f)
                    val barHeight = maxBar * fraction
                    if (hour.precipMm > 0.0) {
                        drawRoundRect(
                            color = precipColor,
                            topLeft = Offset(cx - step * 0.2f, baseline - barHeight),
                            size = Size(step * 0.4f, barHeight.coerceAtLeast(2.dp.toPx())),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        )
                    } else {
                        drawLine(
                            color = precipColor.copy(alpha = 0.45f),
                            start = Offset(cx - step * 0.2f, baseline),
                            end = Offset(cx + step * 0.2f, baseline),
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                    val probability = hour.precipProbabilityPercent
                    if (probability != null && probability > 0) {
                        val layout =
                            textMeasurer.measure(
                                AnnotatedString("$probability%"),
                                style = TextStyle(fontSize = 10.sp, color = secondary),
                            )
                        drawText(
                            textLayoutResult = layout,
                            topLeft =
                                Offset(
                                    cx - layout.size.width / 2f,
                                    baseline - barHeight - layout.size.height - 2.dp.toPx(),
                                ),
                        )
                    }
                }
            }
        } else {
            Canvas(modifier = Modifier.fillMaxWidth().height(56.dp)) {
                val y = size.height / 2f
                drawLine(
                    color = precipColor.copy(alpha = 0.35f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            Text(
                text = stringResource(R.string.precip_none_next),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    val todayForecast = snapshot.daily.firstOrNull { it.date == today }
    if (todayForecast != null) {
        ModalCard {
            Text(
                text =
                    stringResource(
                        R.string.precip_today,
                        WeatherFormat.precipitation(context, todayForecast.precipSumMm, settings.precipUnit),
                    ),
                style = MaterialTheme.typography.titleMedium,
            )
            todayForecast.precipProbabilityMax?.let { probability ->
                Text(
                    text = stringResource(R.string.detail_precipitation_supporting, probability),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            todayForecast.precipHours?.let { hoursWithRain ->
                Text(
                    text = stringResource(R.string.precip_hours_count, hoursWithRain.roundToInt()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val nearest = nearestPrecipitationHour(snapshot.hourly, anchor)
            Text(
                text =
                    stringResource(
                        R.string.precip_nearest,
                        nearest?.let { hourLabel(context, it.time, zone, today) }
                            ?: stringResource(R.string.detail_no_data),
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun UvDetail(
    context: android.content.Context,
    snapshot: WeatherSnapshot,
    settings: Settings,
    zone: ZoneId,
    current: CurrentWeather,
    anchor: Instant,
) {
    val today = anchor.atZone(zone).toLocalDate()
    val dayStart = today.atStartOfDay(zone).toInstant()
    val dayEnd = today.plusDays(1).atStartOfDay(zone).toInstant()
    val todayHours =
        remember(snapshot.hourly, today, zone) {
            snapshot.hourly.filter {
                !it.time.isBefore(dayStart) && it.time.isBefore(dayEnd) && it.uvIndex != null
            }
        }
    var selectedIndex by remember(todayHours.firstOrNull()?.time, todayHours.size) {
        mutableIntStateOf(nearestHourIndex(todayHours, current.time.toEpochMilli()) ?: 0)
    }
    val safeIndex = selectedIndex.coerceIn(0, (todayHours.size - 1).coerceAtLeast(0))
    val selected = todayHours.getOrNull(safeIndex)
    val fallbackCurrentUv =
        snapshot.hourly
            .lastOrNull { !it.time.isAfter(current.time) && Duration.between(it.time, current.time).toMinutes() < 60 }
            ?.uvIndex
            ?: current.uvIndex
    val uv = selected?.uvIndex ?: fallbackCurrentUv
    val levelRes = uv?.let { uvLevel(it).labelRes() }
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val segmentColors =
        listOf(
            primary.copy(alpha = 0.32f),
            primary.copy(alpha = 0.6f),
            tertiary,
            errorColor.copy(alpha = 0.68f),
            errorColor,
        )
    val segmentBounds = listOf(2.5f, 5.5f, 7.5f, 10.5f, 12.0f)
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    if (uv == null) {
        Text(
            text = stringResource(R.string.detail_no_data),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        val levelLabel = stringResource(levelRes!!)
        val gaugeText = stringResource(R.string.uv_scale_a11y, uvValue(uv), levelLabel)
        ModalCard {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .semantics { contentDescription = gaugeText },
            ) {
                Canvas(modifier = Modifier.fillMaxWidth().height(180.dp)) {
                    val center = Offset(size.width / 2f, size.height - 18.dp.toPx())
                    val radius = minOf(size.width / 2f - 18.dp.toPx(), size.height - 30.dp.toPx())
                    val rect = Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius)
                    val stroke = 18.dp.toPx()
                    var start = 0f
                    segmentBounds.forEachIndexed { index, bound ->
                        val end = bound
                        val startAngle = 180f + (start / 12f) * 180f
                        val sweep = ((end - start) / 12f) * 180f
                        drawArc(
                            color = segmentColors[index],
                            startAngle = startAngle,
                            sweepAngle = (sweep - 1.5f).coerceAtLeast(0f),
                            useCenter = false,
                            topLeft = rect.topLeft,
                            size = rect.size,
                            style = Stroke(stroke, cap = StrokeCap.Butt),
                        )
                        start = end
                    }
                    val angle = Math.toRadians((180f + 180f * uvFraction(uv)).toDouble())
                    val marker =
                        Offset(
                            center.x + cos(angle).toFloat() * radius,
                            center.y + sin(angle).toFloat() * radius,
                        )
                    drawCircle(color = surfaceColor, radius = 8.dp.toPx(), center = marker)
                    drawCircle(color = onSurfaceColor, radius = 5.dp.toPx(), center = marker)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = uvValue(uv),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(levelRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val dailyMax = snapshot.daily.firstOrNull { it.date == today }?.uvIndexMax
        if (dailyMax != null) {
            Text(
                text =
                    stringResource(
                        R.string.uv_today_max,
                        "${uvValue(dailyMax)} · ${stringResource(uvLevel(dailyMax).labelRes())}",
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (todayHours.isNotEmpty()) {
            SectionTitle(stringResource(R.string.uv_chart))
            val selectedUv = selected?.uvIndex ?: uv
            val selectedText =
                stringResource(
                    R.string.uv_selected,
                    selected?.let { hourLabel(context, it.time, zone, today) } ?: stringResource(R.string.now),
                    "${uvValue(selectedUv)} · ${stringResource(uvLevel(selectedUv).labelRes())}",
                )
            val chartDescription = "$gaugeText, $selectedText"
            Canvas(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .semantics {
                            role = Role.Button
                            contentDescription = chartDescription
                        }.hourScrub(todayHours.size) { selectedIndex = it },
            ) {
                val count = todayHours.size
                val step = size.width / count
                val baseY = size.height - 8.dp.toPx()
                val maxBar = size.height - 16.dp.toPx()
                todayHours.forEachIndexed { index, hour ->
                    val cx = step * index + step / 2f
                    if (index == safeIndex) {
                        drawRoundRect(
                            color = primary.copy(alpha = 0.14f),
                            topLeft = Offset(step * index + 1.dp.toPx(), 0f),
                            size = Size(step - 2.dp.toPx(), size.height),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                        )
                    }
                    val value = hour.uvIndex ?: 0.0
                    val fraction = (value / 12.0).toFloat().coerceIn(0f, 1f)
                    val barHeight = maxBar * fraction
                    val color =
                        when (uvLevel(value)) {
                            UvLevel.LOW -> segmentColors[0]
                            UvLevel.MODERATE -> segmentColors[1]
                            UvLevel.HIGH -> segmentColors[2]
                            UvLevel.VERY_HIGH -> segmentColors[3]
                            UvLevel.EXTREME -> segmentColors[4]
                        }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(cx - step * 0.25f, baseY - barHeight),
                        size = Size(step * 0.5f, barHeight.coerceAtLeast(2.dp.toPx())),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    )
                }
            }
            SelectedHourCaption(selectedText)
            val protection = uvProtectionRange(todayHours, dayStart, dayEnd)
            Text(
                text =
                    if (protection != null) {
                        stringResource(
                            R.string.uv_protection,
                            WeatherFormat.time(protection.first, zone),
                            WeatherFormat.time(protection.second, zone),
                        )
                    } else {
                        stringResource(R.string.uv_no_protection)
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SunDetail(
    context: android.content.Context,
    snapshot: WeatherSnapshot,
    settings: Settings,
    zone: ZoneId,
    current: CurrentWeather,
    anchor: Instant,
) {
    val today = anchor.atZone(zone).toLocalDate()
    val todayForecast = snapshot.daily.firstOrNull { it.date == today }
    val nextForecast = snapshot.daily.firstOrNull { it.date == today.plusDays(1) }
    val sunrise = todayForecast?.sunrise
    val sunset = todayForecast?.sunset
    if (sunrise == null || sunset == null) {
        Text(
            text = stringResource(R.string.sun_no_data),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val nextSunrise = nextForecast?.sunrise
    val now by produceState(initialValue = Instant.now()) {
        while (true) {
            delay(60_000L)
            value = Instant.now()
        }
    }
    val countdown = sunCountdown(sunrise, sunset, nextSunrise, now)
    var scrubFraction by remember { mutableStateOf<Float?>(null) }
    val displayFraction = scrubFraction ?: countdown.progress
    val displayTime = sunTimeAtFraction(sunrise, sunset, displayFraction)
    val sunriseText = WeatherFormat.time(sunrise, zone)
    val sunsetText = WeatherFormat.time(sunset, zone)
    val arcDescription = stringResource(R.string.sun_arc_a11y, sunriseText, sunsetText)
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outline
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val isDaytime = countdown.phase == SunPhase.DAY
    val arcColor = if (isDaytime) primary else outline.copy(alpha = 0.4f)
    val selectedText =
        stringResource(
            R.string.sun_selected,
            WeatherFormat.time(displayTime, zone),
            (displayFraction * 100f).roundToInt(),
        )
    ModalCard {
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .semantics {
                        role = Role.Button
                        contentDescription = "$arcDescription, $selectedText"
                    }.hourScrub(100) { index ->
                        scrubFraction = (index.coerceIn(0, 99) / 99f)
                    },
        ) {
            val horizonY = size.height * 0.78f
            val center = Offset(size.width / 2f, horizonY)
            val radius = minOf(size.width / 2f - 16.dp.toPx(), horizonY - 10.dp.toPx())
            val rect = Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius)
            drawArc(
                color = outline.copy(alpha = 0.22f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = rect.topLeft,
                size = rect.size,
                style = Stroke(3.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                color = arcColor.copy(alpha = if (scrubFraction != null) 1f else 0.65f),
                startAngle = 180f,
                sweepAngle = 180f * displayFraction,
                useCenter = false,
                topLeft = rect.topLeft,
                size = rect.size,
                style = Stroke(3.dp.toPx(), cap = StrokeCap.Round),
            )
            drawLine(
                color = outline.copy(alpha = 0.55f),
                start = Offset(center.x - radius, horizonY),
                end = Offset(center.x + radius, horizonY),
                strokeWidth = 1.5.dp.toPx(),
            )
            val angle = Math.toRadians((180f + 180f * displayFraction).toDouble())
            val sun =
                if (isDaytime || scrubFraction != null) {
                    Offset(
                        center.x + cos(angle).toFloat() * radius,
                        center.y + sin(angle).toFloat() * radius,
                    )
                } else {
                    Offset(center.x, horizonY + 18.dp.toPx())
                }
            drawCircle(
                color = tertiaryColor.copy(alpha = 0.25f),
                radius = 14.dp.toPx(),
                center = sun,
            )
            drawCircle(color = tertiaryColor, radius = 7.dp.toPx(), center = sun)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                sunriseText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                sunsetText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val remaining = countdown.remaining
        val statusText =
            when {
                countdown.phase == SunPhase.DAY && remaining != null -> {
                    stringResource(R.string.sun_until_sunset, countdownText(context, remaining.toMinutes()))
                }

                countdown.phase == SunPhase.BEFORE_SUNRISE && remaining != null -> {
                    stringResource(R.string.sun_until_sunrise, countdownText(context, remaining.toMinutes()))
                }

                countdown.phase == SunPhase.AFTER_SUNSET && remaining != null -> {
                    stringResource(R.string.sun_until_sunrise, countdownText(context, remaining.toMinutes()))
                }

                else -> {
                    stringResource(R.string.sun_below_horizon)
                }
            }
        Text(
            text = statusText,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        val daylight = Duration.between(sunrise, sunset)
        Text(
            text =
                stringResource(
                    R.string.detail_sun_daylight,
                    countdownText(context, daylight.toMinutes()),
                ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
    }
    if (scrubFraction != null) {
        SelectedHourCaption(selectedText, modifier = Modifier.fillMaxWidth())
    }
}

private fun countdownText(
    context: android.content.Context,
    minutes: Long,
): String {
    val (hours, mins) = formatDurationMinutes(minutes.coerceAtLeast(0))
    return if (mins == 0L) {
        context.getString(R.string.duration_hours, hours.toInt())
    } else {
        context.getString(R.string.duration_hours_minutes, hours.toInt(), mins.toInt())
    }
}
