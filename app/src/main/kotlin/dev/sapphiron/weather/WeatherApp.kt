package dev.sapphiron.weather

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import dev.sapphiron.weather.designsystem.WeatherTheme
import dev.sapphiron.weather.domain.settings.Settings
import dev.sapphiron.weather.domain.settings.SettingsRepository
import dev.sapphiron.weather.domain.settings.ThemeMode
import dev.sapphiron.weather.feature.locations.LocationsRoute
import dev.sapphiron.weather.feature.settings.SettingsRoute
import dev.sapphiron.weather.feature.weather.DaysRoute
import dev.sapphiron.weather.feature.weather.WeatherRoute
import org.koin.core.context.GlobalContext

private enum class AppTab(
    val labelRes: Int,
    val iconRes: Int,
) {
    Weather(R.string.tab_weather, R.drawable.ic_tab_weather),
    Days(R.string.tab_days, R.drawable.ic_tab_days),
    Locations(R.string.tab_locations, R.drawable.ic_tab_places),
    Settings(R.string.tab_settings, R.drawable.ic_tab_settings),
}

@Composable
fun WeatherApp() {
    val settingsRepository = remember { GlobalContext.get().get<SettingsRepository>() }
    val settings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = Settings())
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
                        restore = { names -> names.map { AppTab.valueOf(it) }.toMutableStateList() },
                    ),
            ) { mutableStateListOf(AppTab.Weather) }
        val current = backStack.lastOrNull() ?: AppTab.Weather
        val tabStateHolder = rememberSaveableStateHolder()
        BackHandler(enabled = current != AppTab.Weather) {
            backStack.clear()
            backStack.add(AppTab.Weather)
        }
        Scaffold(
            bottomBar = {
                NavigationBar {
                    AppTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = current == tab,
                            onClick = {
                                backStack.clear()
                                backStack.add(tab)
                            },
                            icon = {
                                Icon(
                                    painter = painterResource(tab.iconRes),
                                    contentDescription = null,
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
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
                    onBack = {
                        if (backStack.size > 1) {
                            backStack.removeLastOrNull()
                        }
                    },
                    entryProvider = { key ->
                        NavEntry(key) {
                            tabStateHolder.SaveableStateProvider(key.name) {
                                when (key) {
                                    AppTab.Weather -> {
                                        WeatherRoute(
                                            onOpenLocations = {
                                                backStack.clear()
                                                backStack.add(AppTab.Locations)
                                            },
                                        )
                                    }

                                    AppTab.Days -> {
                                        DaysRoute()
                                    }

                                    AppTab.Locations -> {
                                        LocationsRoute()
                                    }

                                    AppTab.Settings -> {
                                        SettingsRoute()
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
