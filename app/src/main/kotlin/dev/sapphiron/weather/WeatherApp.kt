package dev.sapphiron.weather

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import dev.sapphiron.weather.designsystem.WeatherTheme
import dev.sapphiron.weather.domain.settings.Settings
import dev.sapphiron.weather.domain.settings.SettingsRepository
import dev.sapphiron.weather.domain.settings.ThemeMode
import dev.sapphiron.weather.feature.locations.LocationsRoute
import dev.sapphiron.weather.feature.settings.SettingsRoute
import dev.sapphiron.weather.feature.weather.WeatherRoute
import org.koin.core.context.GlobalContext

private enum class AppTab(
    val labelRes: Int,
    val symbol: String,
) {
    Weather(R.string.tab_weather, "☀"),
    Locations(R.string.tab_locations, "📍"),
    Settings(R.string.tab_settings, "⚙"),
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
                            icon = { Text(tab.symbol) },
                            label = { Text(stringResource(tab.labelRes)) },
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
                            when (key) {
                                AppTab.Weather -> WeatherRoute()
                                AppTab.Locations -> LocationsRoute()
                                AppTab.Settings -> SettingsRoute()
                            }
                        }
                    },
                )
            }
        }
    }
}
