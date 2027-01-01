package dev.sapphiron.weather.feature.weather

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.sapphiron.weather.core.ui.LocationModeIcon
import dev.sapphiron.weather.core.ui.WeatherFormat
import dev.sapphiron.weather.core.ui.WeatherIcon
import dev.sapphiron.weather.domain.model.CurrentWeather
import dev.sapphiron.weather.domain.model.DailyForecast
import dev.sapphiron.weather.domain.model.Freshness
import dev.sapphiron.weather.domain.model.HourlyPoint
import dev.sapphiron.weather.domain.model.WeatherCondition
import dev.sapphiron.weather.domain.settings.Settings
import dev.sapphiron.weather.domain.settings.TemperatureUnit
import dev.sapphiron.weather.domain.settings.ThemeMode
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun WeatherRoute(
    onOpenLocations: () -> Unit = {},
    onOpenDay: (LocalDate) -> Unit = {},
    viewModel: WeatherViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    WeatherScreen(
        state = state,
        onRefresh = viewModel::refresh,
        onOpenLocations = onOpenLocations,
        onOpenDay = onOpenDay,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen(
    state: WeatherUiState,
    onRefresh: () -> Unit,
    onOpenLocations: () -> Unit = {},
    onOpenDay: (LocalDate) -> Unit = {},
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

    val phase =
        when {
            snapshot != null -> WeatherPhase.Content
            state.error != null -> WeatherPhase.Error
            else -> WeatherPhase.Loading
        }
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(background),
    ) {
        Crossfade(
            targetState = phase,
            animationSpec = tween(320),
            label = "weatherPhase",
            modifier = Modifier.fillMaxSize(),
        ) { currentPhase ->
            when (currentPhase) {
                WeatherPhase.Loading -> {
                    WeatherSkeleton()
                }

                WeatherPhase.Error -> {
                    ErrorContent(onRetry = onRefresh)
                }

                WeatherPhase.Content -> {
                    var pulledToRefresh by remember { mutableStateOf(false) }
                    LaunchedEffect(state.isRefreshing) {
                        if (!state.isRefreshing) {
                            pulledToRefresh = false
                        }
                    }
                    PullToRefreshBox(
                        isRefreshing = state.isRefreshing && pulledToRefresh,
                        onRefresh = {
                            pulledToRefresh = true
                            onRefresh()
                        },
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        WeatherContent(
                            state = state,
                            onRefresh = onRefresh,
                            onOpenLocations = onOpenLocations,
                            onOpenDay = onOpenDay,
                            darkTheme = darkTheme,
                        )
                    }
                }
            }
        }
    }
}

private enum class WeatherPhase {
    Loading,
    Error,
    Content,
}

@Composable
private fun rememberShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "skeletonShimmer")
    val offset by transition.animateFloat(
        initialValue = -600f,
        targetValue = 1600f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 1300, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
        label = "skeletonOffset",
    )
    val base = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val highlight = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(offset, 0f),
        end = Offset(offset + 420f, 0f),
    )
}

@Composable
private fun SkeletonBox(
    modifier: Modifier,
    brush: Brush,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
) {
    Box(
        modifier =
            modifier
                .clip(shape)
                .background(brush),
    )
}

@Composable
private fun WeatherSkeleton() {
    val brush = rememberShimmerBrush()
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SkeletonBox(Modifier.width(190.dp).height(28.dp), brush)
                SkeletonBox(Modifier.width(120.dp).height(14.dp), brush)
            }
            SkeletonBox(Modifier.width(94.dp).height(48.dp), brush, RoundedCornerShape(24.dp))
        }

        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f))
                    .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SkeletonBox(Modifier.size(96.dp), brush, RoundedCornerShape(48.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SkeletonBox(Modifier.width(150.dp).height(64.dp), brush, RoundedCornerShape(18.dp))
                    SkeletonBox(Modifier.width(112.dp).height(24.dp), brush)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBox(Modifier.width(144.dp).height(34.dp), brush, RoundedCornerShape(17.dp))
                SkeletonBox(Modifier.width(86.dp).height(34.dp), brush, RoundedCornerShape(17.dp))
            }
        }

        SkeletonBox(Modifier.width(178.dp).height(24.dp), brush)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            repeat(5) {
                SkeletonBox(Modifier.width(74.dp).height(126.dp), brush, RoundedCornerShape(20.dp))
            }
        }

        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f))
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SkeletonBox(Modifier.width(160.dp).height(22.dp), brush)
                Spacer(Modifier.weight(1f))
                SkeletonBox(Modifier.width(64.dp).height(22.dp), brush)
            }
            SkeletonBox(Modifier.fillMaxWidth().height(164.dp), brush, RoundedCornerShape(16.dp))
        }

        SkeletonBox(Modifier.width(132.dp).height(24.dp), brush)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    repeat(2) {
                        SkeletonBox(Modifier.weight(1f).height(112.dp), brush, RoundedCornerShape(22.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorContent(onRetry: () -> Unit) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.error_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.error_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Button(onClick = onRetry) {
                    Text(stringResource(R.string.retry))
                }
            }
        }
    }
}

@Composable
private fun WeatherContent(
    state: WeatherUiState,
    onRefresh: () -> Unit,
    onOpenLocations: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    darkTheme: Boolean,
) {
    val context = LocalContext.current
    val snapshot = state.snapshot ?: return
    val settings = state.settings
    val zone = remember(state.location?.timezone) { zoneOf(state.location?.timezone) }
    val today = remember(snapshot.fetchedAt) { LocalDate.now(zone) }
    val current = snapshot.current
    val hours =
        remember(snapshot.hourly, today, zone) {
            val cutoff = today.plusDays(5).atStartOfDay(zone).toInstant()
            snapshot.hourly.filter { it.time < cutoff }
        }
    val nowHour = current.time.truncatedTo(ChronoUnit.HOURS)
    val nowIndex =
        hours.indexOfFirst { !it.time.isBefore(nowHour) }.let { index ->
            if (index == -1) hours.lastIndex.coerceAtLeast(0) else index
        }
    var selectedHourMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    val selectedHourIndex = nearestHourIndex(hours, selectedHourMillis) ?: nowIndex
    val safeSelectedHour = selectedHourIndex.coerceIn(0, (hours.size - 1).coerceAtLeast(0))
    val selectHour: (Int) -> Unit = { index ->
        selectedHourMillis =
            if (index == nowIndex) {
                null
            } else {
                hours.getOrNull(index)?.time?.toEpochMilli()
            }
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClick = onOpenLocations),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (state.location != null) {
                        LocationModeIcon(
                            isCurrent = state.location.id == "current",
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text =
                            if (state.location?.id == "current") {
                                state.location
                                    ?.name
                                    ?.takeIf { it.isNotBlank() }
                                    ?: stringResource(R.string.current_location)
                            } else {
                                state.location?.name ?: stringResource(R.string.error_title)
                            },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val chevronColor = MaterialTheme.colorScheme.onSurfaceVariant
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val chevron =
                            Path().apply {
                                moveTo(size.width * 0.34f, size.height * 0.24f)
                                lineTo(size.width * 0.66f, size.height * 0.5f)
                                lineTo(size.width * 0.34f, size.height * 0.76f)
                            }
                        drawPath(
                            path = chevron,
                            color = chevronColor,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                    }
                }
                UpdatedAtText(instant = snapshot.fetchedAt, zone = zone)
            }
            RefreshButton(isRefreshing = state.isRefreshing, onClick = onRefresh)
        }

        AnimatedVisibility(
            visible = state.error != null,
            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
        ) {
            Banner(
                text = stringResource(R.string.error_body),
                container = MaterialTheme.colorScheme.errorContainer,
                content = MaterialTheme.colorScheme.onErrorContainer,
                actionLabel = stringResource(R.string.retry),
                onAction = onRefresh,
            )
        }
        AnimatedVisibility(
            visible = state.freshness == Freshness.STALE || state.freshness == Freshness.OLD,
            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
        ) {
            Banner(
                text = stringResource(R.string.stale_data),
                container = MaterialTheme.colorScheme.secondaryContainer,
                content = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }

        HeroCard(
            current = current,
            day = snapshot.daily.firstOrNull(),
            settings = settings,
            darkTheme = darkTheme,
        )

        if (hours.size >= 2) {
            HourlyTrendCard(
                hours = hours,
                settings = settings,
                zone = zone,
                today = today,
                nowIndex = nowIndex,
                selectedIndex = safeSelectedHour,
                onSelect = selectHour,
            )
        }

        SectionTitle(stringResource(R.string.daily_forecast))
        DailyForecastCard(
            days = snapshot.daily.take(5),
            settings = settings,
            today = today,
            zone = zone,
            onOpenDay = onOpenDay,
        )

        SectionTitle(stringResource(R.string.details))
        DetailsGrid(state)

        Text(
            text = WeatherFormat.dataAttribution(context),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroCard(
    current: CurrentWeather,
    day: DailyForecast?,
    settings: Settings,
    darkTheme: Boolean,
) {
    val context = LocalContext.current
    val containerColor =
        if (darkTheme) {
            Color(0xFF141A2C).copy(alpha = 0.66f)
        } else {
            Color.White.copy(alpha = 0.48f)
        }
    val borderColor = Color.White.copy(alpha = if (darkTheme) 0.14f else 0.62f)

    Surface(
        shape = RoundedCornerShape(30.dp),
        color = containerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                WeatherIcon(
                    condition = current.condition,
                    isDay = current.isDay,
                    modifier = Modifier.size(96.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    AnimatedContent(
                        targetState =
                            WeatherFormat.temperatureShort(
                                context,
                                current.temperatureC,
                                settings.temperatureUnit,
                            ),
                        transitionSpec = {
                            (
                                fadeIn(tween(260)) +
                                    slideInVertically(tween(260)) { height -> height / 12 }
                            ) togetherWith (
                                fadeOut(tween(160)) +
                                    slideOutVertically(tween(160)) { height -> -height / 12 }
                            )
                        },
                        label = "heroTemperature",
                    ) { temperature ->
                        Text(
                            text = temperature,
                            style =
                                MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 68.sp,
                                    lineHeight = 68.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-2).sp,
                                ),
                        )
                    }
                    AnimatedContent(
                        targetState = WeatherFormat.condition(context, current.condition),
                        transitionSpec = {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(140))
                        },
                        label = "heroCondition",
                    ) { condition ->
                        Text(
                            text = condition,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                InfoChip(
                    text =
                        stringResource(
                            R.string.feels_like,
                            WeatherFormat.temperature(context, current.feelsLikeC, settings.temperatureUnit),
                        ),
                )
                day?.let {
                    val minLabel = WeatherFormat.temperatureShort(context, it.tempMinC, settings.temperatureUnit)
                    val maxLabel = WeatherFormat.temperatureShort(context, it.tempMaxC, settings.temperatureUnit)
                    InfoChip(
                        text =
                            if (minLabel == maxLabel) {
                                minLabel
                            } else {
                                WeatherFormat.temperatureRange(
                                    context,
                                    it.tempMinC,
                                    it.tempMaxC,
                                    settings.temperatureUnit,
                                )
                            },
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoChip(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

private const val MIN_REFRESH_SPINNER_VISIBLE_MS = 900L

@Composable
private fun RefreshButton(
    isRefreshing: Boolean,
    onClick: () -> Unit,
) {
    val description = stringResource(R.string.refresh)
    var spinnerVisible by remember { mutableStateOf(isRefreshing) }
    var spinnerStartedAt by remember { mutableLongStateOf(0L) }
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            spinnerStartedAt = SystemClock.uptimeMillis()
            spinnerVisible = true
        } else if (spinnerVisible) {
            val elapsed = SystemClock.uptimeMillis() - spinnerStartedAt
            val remaining = MIN_REFRESH_SPINNER_VISIBLE_MS - elapsed
            if (remaining > 0L) {
                delay(remaining)
            }
            spinnerVisible = false
        }
    }
    IconButton(
        onClick = {
            if (!isRefreshing && !spinnerVisible) {
                onClick()
            }
        },
        modifier =
            Modifier
                .size(48.dp)
                .semantics {
                    contentDescription = description
                },
        colors =
            IconButtonDefaults.iconButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
    ) {
        val contentColor = LocalContentColor.current
        Box(
            modifier = Modifier.size(22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(
                targetState = spinnerVisible,
                animationSpec = tween(durationMillis = 160),
                label = "refreshButtonContent",
            ) { spinning ->
                if (spinning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = contentColor,
                        strokeWidth = 2.5.dp,
                    )
                } else {
                    RefreshIcon(
                        modifier = Modifier.size(20.dp),
                        tint = contentColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdatedAtText(
    instant: Instant,
    zone: ZoneId,
) {
    val now by produceState(initialValue = Instant.now()) {
        while (true) {
            delay(1_000)
            value = Instant.now()
        }
    }
    Text(
        text = WeatherFormat.updatedAt(LocalContext.current, instant, zone, now),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun RefreshIcon(
    modifier: Modifier = Modifier,
    tint: Color,
) {
    Canvas(modifier = modifier) {
        val minSide = minOf(size.width, size.height)
        val scale = minSide / 18f
        val offset = (minSide - 16f * scale) / 2f

        fun coordinate(value: Float): Float = (value - 4f) * scale + offset
        val path =
            Path().apply {
                moveTo(coordinate(17.65f), coordinate(6.35f))
                cubicTo(
                    coordinate(16.2f),
                    coordinate(4.9f),
                    coordinate(14.21f),
                    coordinate(4f),
                    coordinate(12f),
                    coordinate(4f),
                )
                cubicTo(
                    coordinate(7.58f),
                    coordinate(4f),
                    coordinate(4f),
                    coordinate(7.58f),
                    coordinate(4f),
                    coordinate(12f),
                )
                cubicTo(
                    coordinate(4f),
                    coordinate(16.42f),
                    coordinate(7.58f),
                    coordinate(20f),
                    coordinate(12f),
                    coordinate(20f),
                )
                cubicTo(
                    coordinate(15.73f),
                    coordinate(20f),
                    coordinate(18.84f),
                    coordinate(17.45f),
                    coordinate(19.73f),
                    coordinate(14f),
                )
                lineTo(coordinate(17.65f), coordinate(14f))
                cubicTo(
                    coordinate(16.83f),
                    coordinate(16.33f),
                    coordinate(14.61f),
                    coordinate(18f),
                    coordinate(12f),
                    coordinate(18f),
                )
                cubicTo(
                    coordinate(8.69f),
                    coordinate(18f),
                    coordinate(6f),
                    coordinate(15.31f),
                    coordinate(6f),
                    coordinate(12f),
                )
                cubicTo(
                    coordinate(6f),
                    coordinate(8.69f),
                    coordinate(8.69f),
                    coordinate(6f),
                    coordinate(12f),
                    coordinate(6f),
                )
                cubicTo(
                    coordinate(13.66f),
                    coordinate(6f),
                    coordinate(15.14f),
                    coordinate(6.69f),
                    coordinate(16.22f),
                    coordinate(7.78f),
                )
                lineTo(coordinate(13f), coordinate(11f))
                lineTo(coordinate(20f), coordinate(11f))
                lineTo(coordinate(20f), coordinate(4f))
                close()
            }
        drawPath(path = path, color = tint)
    }
}

@Composable
private fun Banner(
    text: String,
    container: Color,
    content: Color,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = container,
        contentColor = content,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = text,
                modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (actionLabel != null && onAction != null) {
                TextButton(onClick = onAction) {
                    Text(
                        text = actionLabel,
                        color = content,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun HourlyTrendCard(
    hours: List<HourlyPoint>,
    settings: Settings,
    zone: ZoneId,
    today: LocalDate,
    nowIndex: Int,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val context = LocalContext.current
    val lastIndex = hours.lastIndex
    val safeIndex = selectedIndex.coerceIn(0, lastIndex)
    val selected = hours[safeIndex]
    var rangeHours by rememberSaveable { mutableIntStateOf(24) }
    var windowStart by remember { mutableFloatStateOf(0f) }
    var windowSpan by remember { mutableFloatStateOf(24f) }

    LaunchedEffect(rangeHours, safeIndex) {
        val targetSpan = rangeHours.toFloat()
        val maxStart = (hours.size - targetSpan).coerceAtLeast(0f)
        var targetStart = windowStart.coerceIn(0f, maxStart)
        val margin = 1.5f
        if (safeIndex < targetStart + margin) {
            targetStart = safeIndex - margin
        } else if (safeIndex > targetStart + targetSpan - margin) {
            targetStart = safeIndex - targetSpan + margin
        }
        targetStart = targetStart.coerceIn(0f, maxStart)
        val startAnimation = Animatable(windowStart)
        val spanAnimation = Animatable(windowSpan)
        coroutineScope {
            launch {
                spanAnimation.animateTo(
                    targetValue = targetSpan,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                ) {
                    windowSpan = value
                }
            }
            launch {
                startAnimation.animateTo(
                    targetValue = targetStart,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                ) {
                    windowStart = value
                }
            }
        }
    }

    val viewportStart = windowStart
    val viewportSpan = windowSpan
    val firstVisible =
        kotlin.math
            .floor(viewportStart)
            .toInt()
            .coerceIn(0, lastIndex)
    val lastVisible =
        kotlin.math
            .ceil(viewportStart + viewportSpan)
            .toInt()
            .coerceIn(0, lastIndex)
    val precipAxisMax =
        remember(hours, firstVisible, lastVisible) {
            max(
                0.2f,
                hours
                    .subList(firstVisible, lastVisible + 1)
                    .maxOfOrNull { it.precipMm.toFloat() } ?: 0f,
            )
        }
    val rawMin =
        remember(hours, firstVisible, lastVisible) {
            hours.subList(firstVisible, lastVisible + 1).minOf { it.temperatureC }.toFloat()
        }
    val rawMax =
        remember(hours, firstVisible, lastVisible) {
            hours.subList(firstVisible, lastVisible + 1).maxOf { it.temperatureC }.toFloat()
        }
    val axis =
        remember(
            rawMin,
            rawMax,
            settings.temperatureUnit,
        ) { niceTemperatureAxis(rawMin, rawMax, settings.temperatureUnit) }
    val minTemp by animateFloatAsState(
        targetValue = axis.minC,
        animationSpec = tween(durationMillis = 320),
        label = "chartMinTemp",
    )
    val maxTemp by animateFloatAsState(
        targetValue = axis.maxC,
        animationSpec = tween(durationMillis = 320),
        label = "chartMaxTemp",
    )
    val selectedTime =
        when {
            safeIndex == nowIndex -> {
                stringResource(R.string.now)
            }

            selected.time.atZone(zone).toLocalDate() == today -> {
                WeatherFormat.hourShort(context, selected.time, zone)
            }

            else -> {
                val day =
                    WeatherFormat.dayLabel(
                        context = context,
                        date = selected.time.atZone(zone).toLocalDate(),
                        today = today,
                        zone = zone,
                        fullWeekday = true,
                    )
                "$day, ${WeatherFormat.hourShort(context, selected.time, zone)}"
            }
        }
    val xLabels =
        (0..4)
            .map { step ->
                (viewportStart + viewportSpan * step / 4f)
                    .roundToInt()
                    .coerceIn(0, lastIndex)
            }.distinct()
    val xAxisLabels = xLabels.map { index -> WeatherFormat.hourShort(context, hours[index].time, zone) }
    val selectedAxisLabel =
        if (safeIndex == nowIndex) {
            stringResource(R.string.now)
        } else {
            WeatherFormat.hourShort(context, selected.time, zone)
        }
    val selectedFraction = ((safeIndex - viewportStart) / viewportSpan).coerceIn(0f, 1f)
    val selectedVisible =
        safeIndex.toFloat() >= viewportStart - 0.5f &&
            safeIndex.toFloat() <= viewportStart + viewportSpan + 0.5f
    val dayBoundaries =
        remember(hours, zone) {
            val baseTime = hours.first().time
            val firstDate = baseTime.atZone(zone).toLocalDate()
            val lastDate =
                hours
                    .last()
                    .time
                    .atZone(zone)
                    .toLocalDate()
            generateSequence(firstDate.plusDays(1)) { date -> date.plusDays(1) }
                .takeWhile { date -> !date.isAfter(lastDate) }
                .map { date ->
                    java.time.Duration
                        .between(baseTime, date.atStartOfDay(zone).toInstant())
                        .toMinutes()
                        .toFloat() / 60f
                }.toList()
        }
    val daySpans =
        remember(hours, zone) {
            val baseTime = hours.first().time
            val firstDate = baseTime.atZone(zone).toLocalDate()
            val lastDate =
                hours
                    .last()
                    .time
                    .atZone(zone)
                    .toLocalDate()
            generateSequence(firstDate) { date -> date.plusDays(1) }
                .takeWhile { date -> !date.isAfter(lastDate) }
                .map { date ->
                    val start =
                        java.time.Duration
                            .between(baseTime, date.atStartOfDay(zone).toInstant())
                            .toMinutes()
                            .toFloat() / 60f
                    val end =
                        java.time.Duration
                            .between(baseTime, date.plusDays(1).atStartOfDay(zone).toInstant())
                            .toMinutes()
                            .toFloat() / 60f
                    DaySpan(date, start, end)
                }.toList()
        }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WeatherIcon(
                    condition = selected.condition,
                    isDay = selected.isDay,
                    modifier = Modifier.size(36.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = selectedTime,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                    Text(
                        text = WeatherFormat.condition(context, selected.condition),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = WeatherFormat.temperatureShort(context, selected.temperatureC, settings.temperatureUnit),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    val probability = selected.precipProbabilityPercent?.takeIf { it > 0 }
                    Text(
                        text =
                            probability?.let {
                                stringResource(R.string.precipitation_short, it)
                            } ?: "\u00A0",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }
            }

            HourRangeControl(selectedHours = rangeHours, onSelect = { rangeHours = it })

            DayBandRow(
                spans = daySpans,
                today = today,
                zone = zone,
                windowStart = viewportStart,
                windowSpan = viewportSpan,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 54.dp, end = 34.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.width(46.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Column(
                        modifier = Modifier.height(104.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(
                            text =
                                WeatherFormat.temperatureTick(
                                    context,
                                    axis.maxC.toDouble(),
                                    settings.temperatureUnit,
                                ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text =
                                WeatherFormat.temperatureTick(
                                    context,
                                    ((axis.minC + axis.maxC) / 2f).toDouble(),
                                    settings.temperatureUnit,
                                ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text =
                                WeatherFormat.temperatureTick(
                                    context,
                                    axis.minC.toDouble(),
                                    settings.temperatureUnit,
                                ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                HourlyChartCanvas(
                    hours = hours,
                    selectedIndex = safeIndex,
                    onSelect = onSelect,
                    windowStart = windowStart,
                    windowSpan = windowSpan,
                    onViewportStartChange = { windowStart = it },
                    dayBoundaries = dayBoundaries,
                    selectedTemperatureLabel =
                        WeatherFormat.temperatureExact(
                            context,
                            selected.temperatureC,
                            settings.temperatureUnit,
                        ),
                    selectedTimeLabel = selectedTime,
                    selectedPrecipitationLabel =
                        WeatherFormat.precipitation(
                            context,
                            selected.precipMm,
                            settings.precipUnit,
                        ),
                    maxPrecip = precipAxisMax,
                    minTemp = minTemp,
                    maxTemp = maxTemp,
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(164.dp),
                )
                Spacer(Modifier.width(4.dp))
                PrecipitationAxis(
                    maxLabel =
                        WeatherFormat.precipitationTick(
                            context,
                            precipAxisMax.toDouble(),
                            settings.precipUnit,
                        ),
                    modifier =
                        Modifier
                            .width(30.dp)
                            .height(164.dp),
                )
            }

            ChartAxisRow(
                labels = xAxisLabels,
                selectedFraction = selectedFraction,
                selectedLabel = selectedAxisLabel,
                selectedVisible = selectedVisible,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 54.dp, end = 34.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(width = 10.dp, height = 4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.tertiary),
                    )
                    Text(
                        text =
                            stringResource(
                                R.string.precipitation_legend,
                                WeatherFormat.precipitationUnit(context, settings.precipUnit),
                            ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.weight(1f))
                val atNow = safeIndex == nowIndex
                val nowResetAlpha by animateFloatAsState(
                    targetValue = if (atNow) 0f else 1f,
                    label = "nowResetAlpha",
                )
                TextButton(
                    onClick = { onSelect(nowIndex) },
                    enabled = !atNow,
                    modifier =
                        Modifier
                            .height(48.dp)
                            .alpha(nowResetAlpha)
                            .then(if (atNow) Modifier.clearAndSetSemantics {} else Modifier),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    Text(stringResource(R.string.now), style = MaterialTheme.typography.labelLarge)
                }
                TextButton(
                    onClick = { onSelect((safeIndex - 1).coerceAtLeast(0)) },
                    enabled = safeIndex > 0,
                    modifier = Modifier.height(48.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    Text(stringResource(R.string.hour_back), style = MaterialTheme.typography.labelLarge)
                }
                TextButton(
                    onClick = { onSelect((safeIndex + 1).coerceAtMost(lastIndex)) },
                    enabled = safeIndex < lastIndex,
                    modifier = Modifier.height(48.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    Text(stringResource(R.string.hour_forward), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun HourRangeControl(
    selectedHours: Int,
    onSelect: (Int) -> Unit,
) {
    val options = listOf(24 to R.string.range_24, 48 to R.string.range_48, 72 to R.string.range_72)
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
        modifier = Modifier.fillMaxWidth().height(48.dp),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(50)),
        ) {
            options.forEach { (hours, labelRes) ->
                val selected = selectedHours == hours
                val containerColor by animateColorAsState(
                    targetValue =
                        if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.Transparent
                        },
                    label = "rangeContainer",
                )
                val contentColor by animateColorAsState(
                    targetValue =
                        if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    label = "rangeContent",
                )
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(containerColor)
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = { onSelect(hours) },
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

internal data class TemperatureAxis(
    val minC: Float,
    val maxC: Float,
)

internal fun niceTemperatureAxis(
    minC: Float,
    maxC: Float,
    unit: TemperatureUnit,
): TemperatureAxis {
    fun toDisplay(celsius: Float): Float = if (unit == TemperatureUnit.FAHRENHEIT) celsius * 9f / 5f + 32f else celsius

    fun fromDisplay(display: Float): Float =
        if (unit == TemperatureUnit.FAHRENHEIT) (display - 32f) * 5f / 9f else display

    val low = toDisplay(minC)
    val high = toDisplay(maxC)
    val center = ((low + high) / 2f).roundToInt().toFloat()
    val requiredStep = maxOf(high - center, center - low)
    val step = maxOf(1f, ceil(requiredStep - 0.001f))
    return TemperatureAxis(fromDisplay(center - step), fromDisplay(center + step))
}

private data class DaySpan(
    val date: LocalDate,
    val start: Float,
    val end: Float,
)

@Composable
private fun DayBandRow(
    spans: List<DaySpan>,
    today: LocalDate,
    zone: ZoneId,
    windowStart: Float,
    windowSpan: Float,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val labelStyle =
        MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    val textMeasurer = rememberTextMeasurer()
    val windowEnd = windowStart + windowSpan
    val visible =
        spans.mapNotNull { span ->
            val left = max(span.start, windowStart)
            val right = minOf(span.end, windowEnd)
            val width = right - left
            if (width > 0.01f) span to width else null
        }
    Row(
        modifier = modifier.height(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        visible.forEach { (span, width) ->
            val label = WeatherFormat.dayLabel(context, span.date, today, zone, fullWeekday = true)
            BoxWithConstraints(
                modifier =
                    Modifier
                        .weight(width)
                        .clipToBounds(),
                contentAlignment = Alignment.Center,
            ) {
                val density = LocalDensity.current
                val availableWidth = with(density) { maxWidth.toPx() - 8.dp.toPx() }
                val labelWidth =
                    remember(label, labelStyle, textMeasurer) {
                        textMeasurer
                            .measure(
                                text = AnnotatedString(label),
                                style = labelStyle,
                                maxLines = 1,
                            ).size.width
                            .toFloat()
                    }
                if (labelWidth <= availableWidth) {
                    Text(
                        text = label,
                        style = labelStyle,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun PrecipitationAxis(
    maxLabel: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
    ) {
        Spacer(Modifier.weight(0.68f))
        Box(modifier = Modifier.weight(0.32f).fillMaxWidth()) {
            Text(
                text = maxLabel,
                modifier = Modifier.align(Alignment.TopEnd),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary,
                maxLines = 1,
            )
            Text(
                text = "0",
                modifier = Modifier.align(Alignment.BottomEnd),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun ChartAxisRow(
    labels: List<String>,
    selectedFraction: Float,
    selectedLabel: String,
    selectedVisible: Boolean,
    modifier: Modifier = Modifier,
) {
    Layout(
        modifier = modifier,
        content = {
            labels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Text(
                    text = selectedLabel,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        },
    ) { measurables, constraints ->
        val labelPlaceables = measurables.dropLast(1).map { it.measure(Constraints()) }
        val selectedChip = measurables.last().measure(Constraints())
        val width = constraints.maxWidth
        val height = maxOf(labelPlaceables.maxOfOrNull { it.height } ?: 0, selectedChip.height)
        val labelXs =
            labelPlaceables.indices.map { index ->
                if (labelPlaceables.lastIndex == 0) {
                    0
                } else {
                    ((width - labelPlaceables[index].width) * index / labelPlaceables.lastIndex).toInt()
                }
            }
        val chipX =
            (width * selectedFraction - selectedChip.width / 2f)
                .roundToInt()
                .coerceIn(0, (width - selectedChip.width).coerceAtLeast(0))
        val gap = 4.dp.roundToPx()
        layout(width, height) {
            labelPlaceables.forEachIndexed { index, label ->
                val overlapsChip =
                    selectedVisible &&
                        labelXs[index] < chipX + selectedChip.width + gap &&
                        labelXs[index] + label.width > chipX - gap
                if (!overlapsChip) {
                    label.placeRelative(labelXs[index], (height - label.height) / 2)
                }
            }
            if (selectedVisible) {
                selectedChip.placeRelative(chipX, (height - selectedChip.height) / 2)
            }
        }
    }
}

@Composable
private fun HourlyChartCanvas(
    hours: List<HourlyPoint>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    windowStart: Float,
    windowSpan: Float,
    onViewportStartChange: (Float) -> Unit,
    dayBoundaries: List<Float>,
    selectedTemperatureLabel: String,
    selectedTimeLabel: String,
    selectedPrecipitationLabel: String,
    maxPrecip: Float,
    minTemp: Float,
    maxTemp: Float,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val dayLineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.26f)
    val surfaceColor = MaterialTheme.colorScheme.surface
    val markerLabelColor = MaterialTheme.colorScheme.inverseSurface
    val markerLabelStyle =
        MaterialTheme.typography.labelSmall.copy(
            color = MaterialTheme.colorScheme.inverseOnSurface,
            fontWeight = FontWeight.Bold,
        )
    val markerSecondaryLabelStyle =
        MaterialTheme.typography.labelSmall.copy(
            color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.78f),
        )
    val textMeasurer = rememberTextMeasurer()
    val markerLabelLayout =
        remember(selectedTemperatureLabel, markerLabelStyle, textMeasurer) {
            textMeasurer.measure(
                text = AnnotatedString(selectedTemperatureLabel),
                style = markerLabelStyle,
                maxLines = 1,
            )
        }
    val markerPrecipLayout =
        remember(selectedPrecipitationLabel, markerSecondaryLabelStyle, textMeasurer) {
            textMeasurer.measure(
                text = AnnotatedString(selectedPrecipitationLabel),
                style = markerSecondaryLabelStyle,
                maxLines = 1,
            )
        }
    val chartDescription =
        stringResource(
            R.string.hourly_chart_a11y,
            selectedTimeLabel,
            selectedTemperatureLabel,
            selectedPrecipitationLabel,
        )
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnViewportStartChange by rememberUpdatedState(onViewportStartChange)
    val currentWindowStart by rememberUpdatedState(windowStart)
    val currentWindowSpan by rememberUpdatedState(windowSpan)
    val animatedSelectedIndex by animateFloatAsState(
        targetValue = selectedIndex.coerceIn(0, hours.lastIndex).toFloat(),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 450f),
        label = "chartSelectedIndex",
    )

    Canvas(
        modifier =
            modifier
                .semantics { contentDescription = chartDescription }
                .pointerInput(hours.size) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val width = size.width.toFloat()
                        if (width <= 0f) {
                            return@awaitEachGesture
                        }
                        var dragging = false
                        var dragBaseStart = currentWindowStart
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (!dragging && !change.isConsumed) {
                                    val tappedHour =
                                        currentWindowStart +
                                            (change.position.x / width) * currentWindowSpan
                                    currentOnSelect(tappedHour.roundToInt().coerceIn(0, hours.lastIndex))
                                }
                                break
                            }
                            if (change.isConsumed) {
                                break
                            }
                            val dx = change.position.x - down.position.x
                            val dy = change.position.y - down.position.y
                            if (!dragging && kotlin.math.abs(dx) > viewConfiguration.touchSlop &&
                                kotlin.math.abs(dx) >= kotlin.math.abs(dy)
                            ) {
                                dragging = true
                                dragBaseStart = currentWindowStart
                            }
                            if (dragging) {
                                val span = currentWindowSpan
                                val maxStart = (hours.size - span).coerceAtLeast(0f)
                                val newStart =
                                    (dragBaseStart - dx * span / width).coerceIn(0f, maxStart)
                                currentOnViewportStartChange(newStart)
                                change.consume()
                            } else if (kotlin.math.abs(dy) > viewConfiguration.touchSlop &&
                                kotlin.math.abs(dy) > kotlin.math.abs(dx)
                            ) {
                                break
                            }
                        }
                    }
                },
    ) {
        if (hours.size < 2) {
            return@Canvas
        }
        val width = size.width
        val height = size.height
        val topPadding = 8.dp.toPx()
        val chartBottom = height * 0.68f
        val lineBottom = chartBottom - 8.dp.toPx()
        val start = windowStart
        val span = windowSpan.coerceAtLeast(1f)
        val end = start + span
        val lastIndex = hours.lastIndex
        val firstVisible =
            kotlin.math
                .floor(start)
                .toInt()
                .coerceIn(0, lastIndex)
        val lastVisible =
            kotlin.math
                .ceil(end)
                .toInt()
                .coerceIn(0, lastIndex)
        val tempSpan = maxTemp - minTemp

        fun xOfHour(hour: Float): Float = ((hour - start) / span) * width

        fun yOf(temp: Float): Float {
            val ratio =
                if (tempSpan > 0.05f) {
                    ((temp - minTemp) / tempSpan).coerceIn(0f, 1f)
                } else {
                    0.5f
                }
            return topPadding + (1f - ratio) * (lineBottom - topPadding)
        }

        listOf(0f, 0.5f, 1f).forEach { fraction ->
            val y = topPadding + fraction * (lineBottom - topPadding)
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        val dayDash =
            PathEffect.dashPathEffect(
                intervals = floatArrayOf(5.dp.toPx(), 4.dp.toPx()),
                phase = 0f,
            )
        dayBoundaries.forEach { boundary ->
            if (boundary > start && boundary < end) {
                val x = xOfHour(boundary)
                if (x in 1f..(width - 1f)) {
                    drawLine(
                        color = dayLineColor,
                        start = Offset(x, 0f),
                        end = Offset(x, height),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dayDash,
                    )
                }
            }
        }

        val barHeightMax = height - chartBottom - 2.dp.toPx()
        for (index in firstVisible..lastVisible) {
            val value = hours[index].precipMm.toFloat()
            if (value > 0f) {
                val barHeight = (value / maxPrecip) * barHeightMax
                if (barHeight > 1f) {
                    val x = xOfHour(index.toFloat())
                    drawRect(
                        color = tertiary.copy(alpha = 0.45f),
                        topLeft = Offset(x - 1.5.dp.toPx(), height - barHeight),
                        size = Size(3.dp.toPx(), barHeight),
                    )
                }
            }
        }

        if (lastVisible > firstVisible) {
            val xs =
                FloatArray(lastVisible - firstVisible + 1) { position ->
                    xOfHour((firstVisible + position).toFloat())
                }
            val ys =
                FloatArray(xs.size) { position ->
                    yOf(hours[firstVisible + position].temperatureC.toFloat())
                }
            val linePath = monotoneSmoothPath(xs, ys, closeToY = null)
            val fillPath = monotoneSmoothPath(xs, ys, closeToY = lineBottom)
            drawPath(
                path = fillPath,
                brush =
                    Brush.verticalGradient(
                        colors = listOf(primary.copy(alpha = 0.28f), primary.copy(alpha = 0f)),
                        startY = topPadding,
                        endY = lineBottom,
                    ),
            )
            drawPath(
                path = linePath,
                color = primary,
                style =
                    Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
            )
        }

        val selectedPosition = animatedSelectedIndex.coerceIn(0f, lastIndex.toFloat())
        val lower =
            kotlin.math
                .floor(selectedPosition)
                .toInt()
                .coerceIn(0, lastIndex)
        val upper =
            kotlin.math
                .ceil(selectedPosition)
                .toInt()
                .coerceIn(0, lastIndex)
        val fraction = selectedPosition - kotlin.math.floor(selectedPosition)
        val selectedTemp =
            hours[lower].temperatureC.toFloat() +
                (hours[upper].temperatureC.toFloat() - hours[lower].temperatureC.toFloat()) * fraction
        if (selectedPosition >= start - 0.5f && selectedPosition <= end + 0.5f) {
            val selectedX = xOfHour(selectedPosition).coerceIn(0f, width)
            val selectedY = yOf(selectedTemp)
            drawLine(
                color = primary.copy(alpha = 0.45f),
                start = Offset(selectedX, 0f),
                end = Offset(selectedX, lineBottom),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = surfaceColor,
                radius = 6.dp.toPx(),
                center = Offset(selectedX, selectedY),
            )
            drawCircle(
                color = primary,
                radius = 4.dp.toPx(),
                center = Offset(selectedX, selectedY),
            )
            drawLine(
                color = primary.copy(alpha = 0.35f),
                start = Offset(selectedX, lineBottom),
                end = Offset(selectedX, height),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round,
            )
            val horizontalPadding = 5.dp.toPx()
            val verticalPadding = 2.dp.toPx()
            val lineGap = 1.dp.toPx()
            val bubbleWidth =
                maxOf(markerLabelLayout.size.width, markerPrecipLayout.size.width) +
                    2f * horizontalPadding
            val bubbleHeight =
                markerLabelLayout.size.height +
                    markerPrecipLayout.size.height +
                    2f * verticalPadding +
                    lineGap
            val bubbleMargin = 2.dp.toPx()
            val bubbleLeft =
                (selectedX - bubbleWidth / 2f).coerceIn(
                    bubbleMargin,
                    (width - bubbleWidth - bubbleMargin).coerceAtLeast(bubbleMargin),
                )
            val aboveTop = selectedY - 7.dp.toPx() - bubbleHeight
            val belowTop = selectedY + 7.dp.toPx()
            val desiredTop =
                when {
                    aboveTop >= bubbleMargin -> aboveTop
                    belowTop + bubbleHeight <= height - bubbleMargin -> belowTop
                    else -> bubbleMargin
                }
            val bubbleTop =
                desiredTop.coerceIn(
                    bubbleMargin,
                    (height - bubbleHeight - bubbleMargin).coerceAtLeast(bubbleMargin),
                )
            drawRoundRect(
                color = markerLabelColor,
                topLeft = Offset(bubbleLeft, bubbleTop),
                size = Size(bubbleWidth, bubbleHeight),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            )
            drawText(
                textLayoutResult = markerLabelLayout,
                topLeft = Offset(bubbleLeft + horizontalPadding, bubbleTop + verticalPadding),
            )
            drawText(
                textLayoutResult = markerPrecipLayout,
                topLeft =
                    Offset(
                        bubbleLeft + horizontalPadding,
                        bubbleTop + verticalPadding + markerLabelLayout.size.height + lineGap,
                    ),
            )
        }
    }
}

internal fun monotoneSmoothPath(
    xs: FloatArray,
    ys: FloatArray,
    closeToY: Float?,
): Path {
    val path = Path()
    if (xs.isEmpty()) {
        return path
    }
    path.moveTo(xs[0], ys[0])
    if (xs.size == 1) {
        if (closeToY != null) {
            path.lineTo(xs[0], closeToY)
            path.close()
        }
        return path
    }
    val slopes = FloatArray(xs.size - 1) { index -> (ys[index + 1] - ys[index]) / (xs[index + 1] - xs[index]) }
    val tangents = FloatArray(xs.size)
    tangents[0] = slopes[0]
    tangents[xs.lastIndex] = slopes[slopes.lastIndex]
    for (index in 1 until xs.lastIndex) {
        val previous = slopes[index - 1]
        val next = slopes[index]
        if (previous * next <= 0f) {
            tangents[index] = 0f
        } else {
            val hPrevious = xs[index] - xs[index - 1]
            val hNext = xs[index + 1] - xs[index]
            val w1 = 2f * hNext + hPrevious
            val w2 = hNext + 2f * hPrevious
            val denominator = w1 / previous + w2 / next
            val tangent = if (kotlin.math.abs(denominator) < 1e-6f) 0f else (w1 + w2) / denominator
            val limit = 3f * minOf(kotlin.math.abs(previous), kotlin.math.abs(next))
            tangents[index] = tangent.coerceIn(-limit, limit)
        }
    }
    for (index in 0 until xs.lastIndex) {
        val dx = (xs[index + 1] - xs[index]) / 3f
        path.cubicTo(
            x1 = xs[index] + dx,
            y1 = ys[index] + tangents[index] * dx,
            x2 = xs[index + 1] - dx,
            y2 = ys[index + 1] - tangents[index + 1] * dx,
            x3 = xs[index + 1],
            y3 = ys[index + 1],
        )
    }
    if (closeToY != null) {
        path.lineTo(xs.last(), closeToY)
        path.lineTo(xs.first(), closeToY)
        path.close()
    }
    return path
}

@Composable
private fun DailyForecastCard(
    days: List<DailyForecast>,
    settings: Settings,
    today: LocalDate,
    zone: ZoneId,
    onOpenDay: (LocalDate) -> Unit,
) {
    val context = LocalContext.current
    var expandedDate by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = expandedDate != null) {
        expandedDate = null
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            days.forEachIndexed { index, day ->
                val dayKey = day.date.toString()
                val expanded = expandedDate == dayKey
                val containerColor by animateColorAsState(
                    targetValue =
                        if (expanded) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                        } else {
                            Color.Transparent
                        },
                    label = "dayRowColor",
                )
                val chevronRotation by animateFloatAsState(
                    targetValue = if (expanded) 180f else 0f,
                    animationSpec = tween(durationMillis = 220),
                    label = "dayChevron",
                )
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(containerColor)
                            .clickable(role = Role.Button) {
                                expandedDate = if (expanded) null else dayKey
                            },
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = WeatherFormat.dayLabel(context, day.date, today, zone, fullWeekday = true),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = WeatherFormat.condition(context, day.condition),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            val probability = day.precipProbabilityMax
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                DetailIcon(DetailIconKind.PRECIPITATION, Modifier.size(14.dp))
                                if (probability != null) {
                                    Text(
                                        text = stringResource(R.string.precipitation_short, probability),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "·",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text =
                                        WeatherFormat.precipitation(
                                            context,
                                            day.precipSumMm,
                                            settings.precipUnit,
                                        ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text =
                                    stringResource(
                                        R.string.daily_temp_max,
                                        WeatherFormat.temperatureShort(
                                            context,
                                            day.tempMaxC,
                                            settings.temperatureUnit,
                                        ),
                                    ),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text =
                                    stringResource(
                                        R.string.daily_temp_min,
                                        WeatherFormat.temperatureShort(
                                            context,
                                            day.tempMinC,
                                            settings.temperatureUnit,
                                        ),
                                    ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val chevronColor = MaterialTheme.colorScheme.onSurfaceVariant
                        Canvas(modifier = Modifier.size(18.dp).rotate(chevronRotation)) {
                            val strokeWidth = 2.dp.toPx()
                            val chevron =
                                Path().apply {
                                    moveTo(size.width * 0.22f, size.height * 0.38f)
                                    lineTo(size.width * 0.5f, size.height * 0.66f)
                                    lineTo(size.width * 0.78f, size.height * 0.38f)
                                }
                            drawPath(
                                path = chevron,
                                color = chevronColor,
                                style =
                                    Stroke(
                                        width = strokeWidth,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round,
                                    ),
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = expanded,
                        enter = expandVertically(tween(260)) + fadeIn(tween(200)),
                        exit = shrinkVertically(tween(220)) + fadeOut(tween(160)),
                    ) {
                        Column(
                            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
                            val feelsMinC = day.feelsLikeMinC
                            val feelsMaxC = day.feelsLikeMaxC
                            val feelsSupporting =
                                if (feelsMinC != null && feelsMaxC != null) {
                                    stringResource(
                                        R.string.daily_feels_range,
                                        WeatherFormat.temperatureShort(
                                            context,
                                            feelsMinC,
                                            settings.temperatureUnit,
                                        ),
                                        WeatherFormat.temperatureShort(
                                            context,
                                            feelsMaxC,
                                            settings.temperatureUnit,
                                        ),
                                    )
                                } else {
                                    null
                                }
                            DailyDetailRow(
                                icon = DetailIconKind.FEELS,
                                title = stringResource(R.string.daily_temperature_title),
                                value =
                                    stringResource(
                                        R.string.daily_temperature_value,
                                        WeatherFormat.temperatureShort(
                                            context,
                                            day.tempMinC,
                                            settings.temperatureUnit,
                                        ),
                                        WeatherFormat.temperatureShort(
                                            context,
                                            day.tempMaxC,
                                            settings.temperatureUnit,
                                        ),
                                    ),
                                supporting = feelsSupporting,
                            )
                            DailyDetailRow(
                                icon = DetailIconKind.PRECIPITATION,
                                title = stringResource(R.string.daily_precip_title),
                                value =
                                    stringResource(
                                        R.string.daily_precip_value,
                                        day.precipProbabilityMax?.let {
                                            stringResource(R.string.precipitation_short, it)
                                        } ?: "—",
                                        WeatherFormat.precipitation(
                                            context,
                                            day.precipSumMm,
                                            settings.precipUnit,
                                        ),
                                    ),
                                supporting =
                                    day.precipHours
                                        ?.takeIf { it >= 1.0 }
                                        ?.let { stringResource(R.string.daily_precip_hours, it.roundToInt()) },
                            )
                            DailyDetailRow(
                                icon = DetailIconKind.WIND,
                                title = stringResource(R.string.daily_wind_title),
                                value =
                                    stringResource(
                                        R.string.daily_wind_value,
                                        WeatherFormat.windDirection(context, day.windDirDeg),
                                        WeatherFormat.wind(context, day.windMaxMs, settings.windUnit),
                                    ),
                                supporting =
                                    stringResource(
                                        R.string.daily_wind_gusts,
                                        WeatherFormat.wind(context, day.windGustMaxMs, settings.windUnit),
                                    ),
                            )
                            day.uvIndexMax?.let { uv ->
                                DailyDetailRow(
                                    icon = DetailIconKind.UV,
                                    title = stringResource(R.string.uv_index),
                                    value = uvValue(uv),
                                    supporting = stringResource(uvLevel(uv).labelRes()),
                                )
                            }
                            TextButton(
                                onClick = { onOpenDay(day.date) },
                                modifier = Modifier.align(Alignment.End),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            ) {
                                Text(stringResource(R.string.daily_open_day))
                            }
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
private fun DailyDetailRow(
    icon: DetailIconKind,
    title: String,
    value: String,
    supporting: String? = null,
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        DetailIcon(icon, Modifier.size(20.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
            supporting?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    val windDirection = WeatherFormat.windDirection(context, current.windDirDeg)
    val windSupporting =
        stringResource(
            R.string.detail_wind_supporting,
            windDirection,
            WeatherFormat.wind(context, current.windGustMs, settings.windUnit),
        )
    val cloudDescription =
        stringResource(
            when {
                current.cloudCoverPercent < 15 -> R.string.detail_cloud_clear
                current.cloudCoverPercent < 50 -> R.string.detail_cloud_partly
                current.cloudCoverPercent < 85 -> R.string.detail_cloud_mostly
                else -> R.string.detail_cloud_overcast
            },
        )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DetailRow {
            DetailCard(
                icon = DetailIconKind.WIND,
                title = stringResource(R.string.detail_wind),
                value = WeatherFormat.wind(context, current.windMs, settings.windUnit),
                supporting = windSupporting,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DetailCard(
                icon = DetailIconKind.PRESSURE,
                title = stringResource(R.string.detail_pressure),
                value = WeatherFormat.pressure(context, current.pressureHpa, settings.pressureUnit),
                supporting = stringResource(R.string.detail_pressure_supporting),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        DetailRow {
            DetailCard(
                icon = DetailIconKind.FEELS,
                title = stringResource(R.string.detail_feels),
                value = WeatherFormat.temperature(context, current.feelsLikeC, settings.temperatureUnit),
                supporting = stringResource(R.string.detail_feels_supporting),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DetailCard(
                icon = DetailIconKind.HUMIDITY,
                title = stringResource(R.string.detail_humidity),
                value = "${current.humidityPercent}%",
                supporting =
                    stringResource(
                        R.string.detail_humidity_supporting,
                        WeatherFormat.temperature(context, current.dewPointC, settings.temperatureUnit),
                    ),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        DetailRow {
            DetailCard(
                icon = DetailIconKind.CLOUD,
                title = stringResource(R.string.detail_cloud),
                value = "${current.cloudCoverPercent}%",
                supporting = cloudDescription,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DetailCard(
                icon = DetailIconKind.PRECIPITATION,
                title = stringResource(R.string.detail_precipitation),
                value = WeatherFormat.precipitation(context, current.precipitationMm, settings.precipUnit),
                supporting =
                    stringResource(
                        R.string.detail_precipitation_supporting,
                        hourly?.precipProbabilityPercent ?: 0,
                    ),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        val zone = remember(state.location?.timezone) { zoneOf(state.location?.timezone) }
        val todayForecast = snapshot.daily.firstOrNull()
        val sunrise = todayForecast?.sunrise
        val sunset = todayForecast?.sunset
        val sunValue =
            if (sunrise != null && sunset != null) {
                stringResource(
                    R.string.detail_sun_range,
                    WeatherFormat.time(sunrise, zone),
                    WeatherFormat.time(sunset, zone),
                )
            } else {
                null
            }
        val sunSupporting =
            if (sunrise != null && sunset != null) {
                val daylight = Duration.between(sunrise, sunset)
                val hours = daylight.toHours().toInt()
                val minutes = (daylight.toMinutes() % 60).toInt()
                val duration =
                    if (minutes == 0) {
                        stringResource(R.string.duration_hours, hours)
                    } else {
                        stringResource(R.string.duration_hours_minutes, hours, minutes)
                    }
                stringResource(R.string.detail_sun_daylight, duration)
            } else {
                ""
            }
        if (current.uvIndex != null || sunValue != null) {
            DetailRow {
                current.uvIndex?.let { uv ->
                    DetailCard(
                        icon = DetailIconKind.UV,
                        title = stringResource(R.string.uv_index),
                        value = uvValue(uv),
                        supporting = stringResource(uvLevel(uv).labelRes()),
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                if (sunValue != null) {
                    DetailCard(
                        icon = DetailIconKind.SUN,
                        title = stringResource(R.string.detail_sun),
                        value = sunValue,
                        supporting = sunSupporting,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
private fun DetailCard(
    icon: DetailIconKind,
    title: String,
    value: String,
    supporting: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)),
        modifier = modifier,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DetailIcon(icon, Modifier.size(22.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private enum class DetailIconKind {
    WIND,
    PRESSURE,
    FEELS,
    HUMIDITY,
    CLOUD,
    PRECIPITATION,
    UV,
    SUN,
}

@Composable
private fun DetailIcon(
    kind: DetailIconKind,
    modifier: Modifier = Modifier,
) {
    val color = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = 2.dp.toPx()
        when (kind) {
            DetailIconKind.WIND -> {
                drawLine(
                    color = color,
                    start = Offset(w * 0.12f, h * 0.3f),
                    end = Offset(w * 0.84f, h * 0.3f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.24f, h * 0.52f),
                    end = Offset(w * 0.94f, h * 0.52f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.08f, h * 0.74f),
                    end = Offset(w * 0.68f, h * 0.74f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
            }

            DetailIconKind.PRESSURE -> {
                drawArc(
                    color = color,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(w * 0.12f, h * 0.2f),
                    size = Size(w * 0.76f, h * 0.76f),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.5f, h * 0.58f),
                    end = Offset(w * 0.74f, h * 0.36f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
                drawCircle(color = color, radius = strokeWidth * 0.9f, center = Offset(w * 0.5f, h * 0.58f))
            }

            DetailIconKind.FEELS -> {
                drawLine(
                    color = color,
                    start = Offset(w * 0.5f, h * 0.12f),
                    end = Offset(w * 0.5f, h * 0.62f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = color,
                    radius = w * 0.16f,
                    center = Offset(w * 0.5f, h * 0.72f),
                    style = Stroke(width = strokeWidth),
                )
            }

            DetailIconKind.HUMIDITY -> {
                val path =
                    Path().apply {
                        moveTo(w * 0.5f, h * 0.1f)
                        cubicTo(w * 0.78f, h * 0.42f, w * 0.8f, h * 0.8f, w * 0.5f, h * 0.9f)
                        cubicTo(w * 0.2f, h * 0.8f, w * 0.22f, h * 0.42f, w * 0.5f, h * 0.1f)
                        close()
                    }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            DetailIconKind.CLOUD -> {
                drawCircle(
                    color = color,
                    radius = w * 0.17f,
                    center = Offset(w * 0.38f, h * 0.52f),
                    style = Stroke(width = strokeWidth),
                )
                drawCircle(
                    color = color,
                    radius = w * 0.21f,
                    center = Offset(w * 0.61f, h * 0.46f),
                    style = Stroke(width = strokeWidth),
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.22f, h * 0.7f),
                    end = Offset(w * 0.78f, h * 0.7f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
            }

            DetailIconKind.PRECIPITATION -> {
                repeat(3) { index ->
                    val x = w * (0.28f + index * 0.22f)
                    drawLine(
                        color = color,
                        start = Offset(x, h * 0.28f),
                        end = Offset(x - w * 0.08f, h * 0.78f),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round,
                    )
                }
            }

            DetailIconKind.SUN -> {
                val horizonY = h * 0.74f
                val cx = w * 0.5f
                val cy = horizonY
                val radius = w * 0.22f
                drawLine(
                    color = color,
                    start = Offset(w * 0.12f, horizonY),
                    end = Offset(w * 0.88f, horizonY),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
                drawArc(
                    color = color,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - radius, cy - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
                listOf(-135f, -90f, -45f).forEach { angleDeg ->
                    val angle = Math.toRadians(angleDeg.toDouble())
                    val cos = kotlin.math.cos(angle).toFloat()
                    val sin = kotlin.math.sin(angle).toFloat()
                    drawLine(
                        color = color,
                        start = Offset(cx + cos * (radius + w * 0.07f), cy + sin * (radius + w * 0.07f)),
                        end = Offset(cx + cos * (radius + w * 0.2f), cy + sin * (radius + w * 0.2f)),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round,
                    )
                }
            }

            DetailIconKind.UV -> {
                drawCircle(
                    color = color,
                    radius = w * 0.2f,
                    center = Offset(w * 0.5f, h * 0.5f),
                    style = Stroke(width = strokeWidth),
                )
                repeat(8) { index ->
                    val angle = Math.toRadians(index * 45.0)
                    val cos = kotlin.math.cos(angle).toFloat()
                    val sin = kotlin.math.sin(angle).toFloat()
                    drawLine(
                        color = color,
                        start = Offset(w * 0.5f + cos * w * 0.31f, h * 0.5f + sin * h * 0.31f),
                        end = Offset(w * 0.5f + cos * w * 0.44f, h * 0.5f + sin * h * 0.44f),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

private fun zoneOf(id: String?): ZoneId =
    runCatching { ZoneId.of(id ?: "Europe/Moscow") }.getOrDefault(ZoneId.of("Europe/Moscow"))

@Composable
internal fun weatherBackgroundBrush(
    condition: WeatherCondition?,
    isDay: Boolean,
    darkTheme: Boolean,
): Brush {
    val background = MaterialTheme.colorScheme.background
    val colors =
        if (darkTheme) {
            when (condition) {
                WeatherCondition.CLEAR, WeatherCondition.MAINLY_CLEAR -> {
                    if (isDay) {
                        listOf(Color(0xFF1B2A52), Color(0xFF2D4377), background)
                    } else {
                        listOf(Color(0xFF0B1120), Color(0xFF172340), background)
                    }
                }

                WeatherCondition.PARTLY_CLOUDY -> {
                    listOf(Color(0xFF1D2B4D), Color(0xFF2E4069), background)
                }

                WeatherCondition.OVERCAST, WeatherCondition.UNKNOWN, WeatherCondition.FOG -> {
                    listOf(Color(0xFF232734), Color(0xFF353C4F), background)
                }

                WeatherCondition.DRIZZLE, WeatherCondition.FREEZING_DRIZZLE,
                WeatherCondition.RAIN, WeatherCondition.FREEZING_RAIN,
                WeatherCondition.RAIN_SHOWERS,
                -> {
                    listOf(Color(0xFF16263F), Color(0xFF273E60), background)
                }

                WeatherCondition.SNOW, WeatherCondition.SNOW_SHOWERS -> {
                    listOf(Color(0xFF1E2C40), Color(0xFF34475F), background)
                }

                WeatherCondition.THUNDERSTORM -> {
                    listOf(Color(0xFF1E2038), Color(0xFF383B5E), background)
                }

                null -> {
                    listOf(Color(0xFF232734), Color(0xFF353C4F), background)
                }
            }
        } else {
            when (condition) {
                WeatherCondition.CLEAR, WeatherCondition.MAINLY_CLEAR -> {
                    if (isDay) {
                        listOf(Color(0xFF8AA4DE), Color(0xFFDCE4F6), background)
                    } else {
                        listOf(Color(0xFF7C88AE), Color(0xFFCFD5E8), background)
                    }
                }

                WeatherCondition.PARTLY_CLOUDY -> {
                    if (isDay) {
                        listOf(Color(0xFF829BD6), Color(0xFFD9E1F4), background)
                    } else {
                        listOf(Color(0xFF7C88AE), Color(0xFFCFD5E8), background)
                    }
                }

                WeatherCondition.OVERCAST, WeatherCondition.UNKNOWN, WeatherCondition.FOG -> {
                    listOf(Color(0xFF949CB0), Color(0xFFDBDEE7), background)
                }

                WeatherCondition.DRIZZLE, WeatherCondition.FREEZING_DRIZZLE,
                WeatherCondition.RAIN, WeatherCondition.FREEZING_RAIN,
                WeatherCondition.RAIN_SHOWERS,
                -> {
                    listOf(Color(0xFF6A83B0), Color(0xFFCCD6EA), background)
                }

                WeatherCondition.SNOW, WeatherCondition.SNOW_SHOWERS -> {
                    listOf(Color(0xFF8496B3), Color(0xFFDAE1ED), background)
                }

                WeatherCondition.THUNDERSTORM -> {
                    listOf(Color(0xFF5A6084), Color(0xFFC0C4D8), background)
                }

                null -> {
                    listOf(Color(0xFF949CB0), Color(0xFFDBDEE7), background)
                }
            }
        }
    return Brush.verticalGradient(colors)
}
