package dev.sapphiron.weather

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import dev.sapphiron.weather.core.ui.appVersion
import dev.sapphiron.weather.designsystem.SynopTabIcons
import dev.sapphiron.weather.designsystem.WeatherTheme
import dev.sapphiron.weather.domain.settings.Settings
import dev.sapphiron.weather.domain.settings.SettingsRepository
import dev.sapphiron.weather.domain.settings.ThemeMode
import dev.sapphiron.weather.domain.update.AppUpdate
import dev.sapphiron.weather.domain.update.UpdateRepository
import dev.sapphiron.weather.feature.locations.LocationsRoute
import dev.sapphiron.weather.feature.settings.SettingsRoute
import dev.sapphiron.weather.feature.weather.DaysRoute
import dev.sapphiron.weather.feature.weather.ForecastRoute
import dev.sapphiron.weather.feature.weather.WeatherRoute
import org.koin.core.context.GlobalContext

private enum class AppScreen {
    Weather,
    Forecast,
    Locations,
    Day,
    Settings,
}

private enum class AppTab(
    val screen: AppScreen,
    val labelRes: Int,
    val icon: ImageVector,
) {
    Weather(AppScreen.Weather, R.string.tab_weather, SynopTabIcons.Weather),
    Forecast(AppScreen.Forecast, R.string.tab_forecast, SynopTabIcons.Forecast),
}

@Composable
fun WeatherApp(
    deepLink: WidgetDeepLink? = null,
    onDeepLinkHandled: () -> Unit = {},
) {
    val settingsRepository = remember { GlobalContext.get().get<SettingsRepository>() }
    val settings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = Settings())
    val context = LocalContext.current
    var availableUpdate by remember { mutableStateOf<AppUpdate?>(null) }
    var updateCheckToken by remember { mutableIntStateOf(0) }
    LaunchedEffect(updateCheckToken) {
        if (!context.packageName.endsWith(".debug")) {
            val updateRepository = GlobalContext.get().get<UpdateRepository>()
            updateRepository.checkForUpdate(appVersion(context), force = false).onSuccess { availableUpdate = it }
        }
    }
    val darkTheme =
        when (settings.themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    WeatherTheme(darkTheme = darkTheme) {
        val backStack =
            rememberSaveable(
                saver =
                    listSaver(
                        save = { stack -> stack.map { it.name } },
                        restore = { names -> names.map { AppScreen.valueOf(it) }.toMutableStateList() },
                    ),
            ) { mutableStateListOf(AppScreen.Weather) }
        var pendingDaysDate by remember { mutableStateOf<String?>(null) }
        var pendingHourMillis by remember { mutableStateOf<Long?>(null) }
        val screenStateHolder = rememberSaveableStateHolder()
        LaunchedEffect(deepLink) {
            when (val link = deepLink) {
                null -> {
                    return@LaunchedEffect
                }

                WidgetDeepLink.Home -> {
                    backStack.clear()
                    backStack.add(AppScreen.Weather)
                }

                WidgetDeepLink.Update -> {
                    backStack.clear()
                    backStack.add(AppScreen.Weather)
                    updateCheckToken++
                }

                is WidgetDeepLink.Hour -> {
                    backStack.clear()
                    backStack.add(AppScreen.Weather)
                    pendingHourMillis = link.epochMillis
                }

                is WidgetDeepLink.Day -> {
                    backStack.clear()
                    backStack.add(AppScreen.Weather)
                    pendingDaysDate = link.date
                    backStack.add(AppScreen.Day)
                }
            }
            onDeepLinkHandled()
        }
        val current = backStack.lastOrNull() ?: AppScreen.Weather
        val activeTab = AppTab.entries.firstOrNull { it.screen == current }

        fun pop() {
            if (backStack.size > 1) {
                backStack.removeLastOrNull()
            }
        }

        fun selectTab(tab: AppTab) {
            if (backStack.lastOrNull() == tab.screen) {
                return
            }
            backStack.clear()
            backStack.add(tab.screen)
        }
        BackHandler(enabled = backStack.size > 1 || current != AppScreen.Weather) {
            if (backStack.size > 1) {
                pop()
            } else {
                backStack.clear()
                backStack.add(AppScreen.Weather)
            }
        }
        Scaffold(
            bottomBar = {
                if (activeTab != null) {
                    SynopTabBar(current = activeTab, onSelect = ::selectTab)
                }
            },
        ) { padding ->
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(padding),
            ) {
                NavDisplay(
                    backStack = backStack,
                    onBack = { pop() },
                    entryProvider = { key ->
                        NavEntry(key) {
                            screenStateHolder.SaveableStateProvider(key.name) {
                                when (key) {
                                    AppScreen.Weather -> {
                                        WeatherRoute(
                                            onOpenLocations = { backStack.add(AppScreen.Locations) },
                                            onOpenSettings = { backStack.add(AppScreen.Settings) },
                                            onOpenForecast = { selectTab(AppTab.Forecast) },
                                            onOpenDay = { date ->
                                                pendingDaysDate = date.toString()
                                                backStack.add(AppScreen.Day)
                                            },
                                            availableUpdate = availableUpdate,
                                            pendingHourMillis = pendingHourMillis,
                                            onHourConsumed = { pendingHourMillis = null },
                                        )
                                    }

                                    AppScreen.Forecast -> {
                                        ForecastRoute(
                                            onOpenDay = { date ->
                                                pendingDaysDate = date.toString()
                                                backStack.add(AppScreen.Day)
                                            },
                                        )
                                    }

                                    AppScreen.Locations -> {
                                        LocationsRoute(onBack = { pop() })
                                    }

                                    AppScreen.Day -> {
                                        DaysRoute(
                                            openDateKey = pendingDaysDate,
                                            onOpenDateConsumed = { pendingDaysDate = null },
                                            onBack = { pop() },
                                        )
                                    }

                                    AppScreen.Settings -> {
                                        SettingsRoute(onBack = { pop() })
                                    }
                                }
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun SynopTabBar(
    current: AppTab,
    onSelect: (AppTab) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppTab.entries.forEach { tab ->
                    val selected = current == tab
                    val contentColor by animateColorAsState(
                        targetValue =
                            if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        label = "tabContent",
                    )
                    val pillColor by animateColorAsState(
                        targetValue =
                            if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                Color.Transparent
                            },
                        label = "tabPill",
                    )
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .selectable(
                                    selected = selected,
                                    onClick = { onSelect(tab) },
                                    role = Role.Tab,
                                ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .width(54.dp)
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(pillColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
