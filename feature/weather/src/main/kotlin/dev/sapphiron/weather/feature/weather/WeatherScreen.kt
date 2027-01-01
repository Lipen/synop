package dev.sapphiron.weather.feature.weather

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.sapphiron.weather.core.ui.WeatherFormat
import dev.sapphiron.weather.core.ui.WeatherIcon
import dev.sapphiron.weather.domain.model.DailyForecast
import dev.sapphiron.weather.domain.model.Freshness
import dev.sapphiron.weather.domain.model.HourlyPoint
import dev.sapphiron.weather.domain.model.WeatherCondition
import dev.sapphiron.weather.domain.settings.Settings
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.max

@Composable
fun WeatherRoute(viewModel: WeatherViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    WeatherScreen(state = state, onRefresh = viewModel::refresh)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen(
    state: WeatherUiState,
    onRefresh: () -> Unit,
) {
    val context = LocalContext.current
    val darkTheme = isSystemInDarkTheme()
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
            snapshot == null && state.error != null -> {
                ErrorContent(onRetry = onRefresh)
            }

            snapshot == null -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(16.dp))
                    Text(stringResource(R.string.loading_weather))
                }
            }

            else -> {
                PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    WeatherContent(
                        state = state,
                        onRefresh = onRefresh,
                    )
                }
            }
        }
    }
}

@Composable
private fun ErrorContent(onRetry: () -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.error_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.error_body),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text(stringResource(R.string.retry))
        }
    }
}

@Composable
private fun WeatherContent(
    state: WeatherUiState,
    onRefresh: () -> Unit,
) {
    val context = LocalContext.current
    val snapshot = state.snapshot ?: return
    val settings = state.settings
    val zone = remember(state.location?.timezone) { zoneOf(state.location?.timezone) }
    val today = remember(snapshot.fetchedAt) { LocalDate.now(zone) }
    val current = snapshot.current

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text =
                        if (state.location?.id == "current") {
                            stringResource(R.string.current_location)
                        } else {
                            state.location?.name ?: stringResource(R.string.error_title)
                        },
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = WeatherFormat.updatedAt(context, snapshot.fetchedAt, zone),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onRefresh) {
                Text(stringResource(R.string.refresh))
            }
        }

        if (state.error != null) {
            Banner(
                text = stringResource(R.string.error_body),
                container = MaterialTheme.colorScheme.errorContainer,
                content = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
        if (state.freshness == Freshness.STALE || state.freshness == Freshness.OLD) {
            Banner(
                text = stringResource(R.string.stale_data),
                container = MaterialTheme.colorScheme.secondaryContainer,
                content = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WeatherIcon(
                condition = current.condition,
                isDay = current.isDay,
                modifier = Modifier.size(96.dp),
            )
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    text = WeatherFormat.temperatureShort(context, current.temperatureC, settings.temperatureUnit),
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = WeatherFormat.condition(context, current.condition),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text =
                        stringResource(
                            R.string.feels_like,
                            WeatherFormat.temperature(context, current.feelsLikeC, settings.temperatureUnit),
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                snapshot.daily.firstOrNull()?.let { day ->
                    Text(
                        text =
                            WeatherFormat.temperatureRange(
                                context,
                                day.tempMinC,
                                day.tempMaxC,
                                settings.temperatureUnit,
                            ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        SectionTitle(stringResource(R.string.hourly_forecast))
        HourlyStrip(snapshot.hourly.take(24), settings, zone)
        HourlyChart(snapshot.hourly.take(48))

        SectionTitle(stringResource(R.string.daily_forecast))
        DailyList(snapshot.daily, settings, today, zone)

        SectionTitle(stringResource(R.string.details))
        DetailsGrid(state)

        Text(
            text = WeatherFormat.dataAttribution(context),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Banner(
    text: String,
    container: Color,
    content: Color,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = container,
        contentColor = content,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            style = MaterialTheme.typography.bodyMedium,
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

@Composable
private fun HourlyStrip(
    hours: List<HourlyPoint>,
    settings: Settings,
    zone: ZoneId,
) {
    val context = LocalContext.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        hours.forEach { hour ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.width(52.dp),
            ) {
                Text(
                    text = WeatherFormat.time(hour.time, zone),
                    style = MaterialTheme.typography.labelMedium,
                )
                WeatherIcon(
                    condition = hour.condition,
                    isDay = hour.isDay,
                    modifier = Modifier.size(32.dp),
                )
                Text(
                    text = WeatherFormat.temperatureShort(context, hour.temperatureC, settings.temperatureUnit),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                val probability = hour.precipProbabilityPercent
                if (probability != null && probability > 0) {
                    Text(
                        text = stringResource(R.string.precipitation_short, probability),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun HourlyChart(hours: List<HourlyPoint>) {
    if (hours.size < 2) return
    val lineColor = MaterialTheme.colorScheme.primary
    val barColor = MaterialTheme.colorScheme.tertiary

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .padding(12.dp),
        ) {
            val w = size.width
            val h = size.height
            val barArea = h * 0.35f
            val chartHeight = h - barArea

            val minTempFloat = hours.minOf { it.temperatureC }.toFloat()
            val maxTempFloat = hours.maxOf { it.temperatureC }.toFloat()
            val rangeFloat = max(0.5, (maxTempFloat - minTempFloat).toDouble()).toFloat()
            val maxPrecipFloat = max(0.5, hours.maxOfOrNull { it.precipMm } ?: 0.5).toFloat()
            hours.forEachIndexed { index, hour ->
                val x = w * index / (hours.size - 1)
                val barHeight = (hour.precipMm.toFloat() / maxPrecipFloat) * barArea
                if (barHeight > 0.5f) {
                    drawRect(
                        color = barColor.copy(alpha = 0.35f),
                        topLeft = Offset(x - 2.dp.toPx(), h - barHeight),
                        size = Size(4.dp.toPx(), barHeight),
                    )
                }
            }

            val path = Path()
            hours.forEachIndexed { index, hour ->
                val x = w * index / (hours.size - 1)
                val normalized = (hour.temperatureC.toFloat() - minTempFloat) / rangeFloat
                val y = chartHeight - normalized * chartHeight * 0.9f
                if (index == 0) {
                    path.moveTo(x, y)
                } else {
                    path.lineTo(x, y)
                }
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
private fun DailyList(
    days: List<DailyForecast>,
    settings: Settings,
    today: LocalDate,
    zone: ZoneId,
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        days.forEach { day ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = WeatherFormat.dayLabel(context, day.date, today, zone),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                )
                val probability = day.precipProbabilityMax
                if (probability != null && probability > 0) {
                    Text(
                        text = stringResource(R.string.precipitation_short, probability),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.width(44.dp),
                        textAlign = TextAlign.End,
                    )
                } else {
                    Spacer(Modifier.width(44.dp))
                }
                WeatherIcon(
                    condition = day.condition,
                    isDay = true,
                    modifier =
                        Modifier
                            .padding(horizontal = 8.dp)
                            .size(32.dp),
                )
                Text(
                    text =
                        WeatherFormat.temperatureRange(
                            context,
                            day.tempMinC,
                            day.tempMaxC,
                            settings.temperatureUnit,
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(96.dp),
                )
            }
        }
    }
}

@Composable
private fun DetailsGrid(state: WeatherUiState) {
    val context = LocalContext.current
    val snapshot = state.snapshot ?: return
    val settings = state.settings
    val current = snapshot.current
    val hourly = snapshot.hourly.firstOrNull()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DetailCard(
                title = stringResource(R.string.detail_wind),
                value =
                    stringResource(
                        R.string.detail_wind_value,
                        WeatherFormat.wind(context, current.windMs, settings.windUnit),
                        WeatherFormat.windDirection(context, current.windDirDeg),
                        WeatherFormat.wind(context, current.windGustMs, settings.windUnit),
                    ),
                modifier = Modifier.weight(1f),
            )
            DetailCard(
                title = stringResource(R.string.detail_pressure),
                value = WeatherFormat.pressure(context, current.pressureHpa, settings.pressureUnit),
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DetailCard(
                title = stringResource(R.string.detail_humidity),
                value =
                    stringResource(
                        R.string.detail_humidity_value,
                        current.humidityPercent,
                        WeatherFormat.temperature(context, current.dewPointC, settings.temperatureUnit),
                    ),
                modifier = Modifier.weight(1f),
            )
            DetailCard(
                title = stringResource(R.string.detail_cloud),
                value = "${current.cloudCoverPercent}%",
                modifier = Modifier.weight(1f),
            )
        }
        DetailCard(
            title = stringResource(R.string.detail_precipitation),
            value =
                stringResource(
                    R.string.detail_precipitation_value,
                    WeatherFormat.precipitation(context, current.precipitationMm, settings.precipUnit),
                    hourly?.precipProbabilityPercent ?: 0,
                ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun DetailCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

private fun zoneOf(id: String?): ZoneId =
    runCatching { ZoneId.of(id ?: "Europe/Moscow") }.getOrDefault(ZoneId.of("Europe/Moscow"))

@Composable
private fun weatherBackgroundBrush(
    condition: WeatherCondition?,
    isDay: Boolean,
    darkTheme: Boolean,
): Brush {
    val tint =
        when (condition) {
            WeatherCondition.CLEAR, WeatherCondition.MAINLY_CLEAR -> {
                if (isDay) Color(0xFF9FD3FF) else Color(0xFF2D4263)
            }

            WeatherCondition.PARTLY_CLOUDY -> {
                Color(0xFFB9D8F2)
            }

            WeatherCondition.OVERCAST, WeatherCondition.UNKNOWN, WeatherCondition.FOG -> {
                Color(0xFFC6D5E2)
            }

            WeatherCondition.DRIZZLE, WeatherCondition.FREEZING_DRIZZLE,
            WeatherCondition.RAIN, WeatherCondition.FREEZING_RAIN,
            WeatherCondition.RAIN_SHOWERS,
            -> {
                Color(0xFF9EBAD4)
            }

            WeatherCondition.SNOW, WeatherCondition.SNOW_SHOWERS -> {
                Color(0xFFDCEBF8)
            }

            WeatherCondition.THUNDERSTORM -> {
                Color(0xFF9CA6BE)
            }

            null -> {
                Color(0xFFC6D5E2)
            }
        }
    val alpha = if (darkTheme) 0.45f else 0.8f
    return Brush.verticalGradient(
        listOf(
            tint.copy(alpha = alpha),
            MaterialTheme.colorScheme.background,
        ),
    )
}
