package dev.sapphiron.weather

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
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
import dev.sapphiron.weather.feature.weather.ForecastRoute
import dev.sapphiron.weather.feature.weather.WeatherRoute
import org.koin.core.context.GlobalContext

private enum class AppScreen {
    Weather,
    Day,
    Forecast,
    Locations,
    Settings,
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
                        restore = { names -> names.map { AppScreen.valueOf(it) }.toMutableStateList() },
                    ),
            ) { mutableStateListOf(AppScreen.Weather) }
        var pendingDaysDate by remember { mutableStateOf<String?>(null) }
        val screenStateHolder = rememberSaveableStateHolder()

        fun pop() {
            if (backStack.size > 1) {
                backStack.removeLastOrNull()
            }
        }
        BackHandler(enabled = backStack.size > 1) {
            pop()
        }
        Scaffold { padding ->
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
                                            onOpenForecast = { backStack.add(AppScreen.Forecast) },
                                            onOpenDay = { date ->
                                                pendingDaysDate = date.toString()
                                                backStack.add(AppScreen.Day)
                                            },
                                        )
                                    }

                                    AppScreen.Day -> {
                                        DaysRoute(
                                            openDateKey = pendingDaysDate,
                                            onOpenDateConsumed = { pendingDaysDate = null },
                                            onBack = { pop() },
                                        )
                                    }

                                    AppScreen.Forecast -> {
                                        ForecastRoute(
                                            onOpenDay = { date ->
                                                pendingDaysDate = date.toString()
                                                backStack.add(AppScreen.Day)
                                            },
                                            onBack = { pop() },
                                        )
                                    }

                                    AppScreen.Locations -> {
                                        LocationsRoute(onBack = { pop() })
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
