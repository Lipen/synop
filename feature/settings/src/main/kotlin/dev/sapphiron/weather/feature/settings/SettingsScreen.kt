package dev.sapphiron.weather.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.sapphiron.weather.core.ui.AppLanguage
import dev.sapphiron.weather.domain.settings.PrecipUnit
import dev.sapphiron.weather.domain.settings.PressureUnit
import dev.sapphiron.weather.domain.settings.Settings
import dev.sapphiron.weather.domain.settings.TemperatureUnit
import dev.sapphiron.weather.domain.settings.ThemeMode
import dev.sapphiron.weather.domain.settings.WindUnit
import org.koin.androidx.compose.koinViewModel

@Composable
fun SettingsRoute(viewModel: SettingsViewModel = koinViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    SettingsScreen(
        settings = settings,
        language = language,
        onTemperatureUnit = viewModel::setTemperatureUnit,
        onWindUnit = viewModel::setWindUnit,
        onPressureUnit = viewModel::setPressureUnit,
        onPrecipUnit = viewModel::setPrecipUnit,
        onThemeMode = viewModel::setThemeMode,
        onLanguage = viewModel::setLanguage,
        onRefreshInterval = viewModel::setRefreshInterval,
        onNotificationsEnabled = viewModel::setNotificationsEnabled,
    )
}

@Composable
fun SettingsScreen(
    settings: Settings,
    language: AppLanguage,
    onTemperatureUnit: (TemperatureUnit) -> Unit,
    onWindUnit: (WindUnit) -> Unit,
    onPressureUnit: (PressureUnit) -> Unit,
    onPrecipUnit: (PrecipUnit) -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onLanguage: (AppLanguage) -> Unit,
    onRefreshInterval: (Int) -> Unit,
    onNotificationsEnabled: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    var permissionDenied by remember { mutableStateOf(false) }

    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                permissionDenied = false
                onNotificationsEnabled(true)
            } else {
                permissionDenied = true
            }
        }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineSmall,
        )

        Section(stringResource(R.string.section_units))
        OptionLabel(stringResource(R.string.unit_temperature))
        OptionRow(stringResource(R.string.temperature_celsius), settings.temperatureUnit == TemperatureUnit.CELSIUS) {
            onTemperatureUnit(TemperatureUnit.CELSIUS)
        }
        OptionRow(
            stringResource(R.string.temperature_fahrenheit),
            settings.temperatureUnit == TemperatureUnit.FAHRENHEIT,
        ) {
            onTemperatureUnit(TemperatureUnit.FAHRENHEIT)
        }

        OptionLabel(stringResource(R.string.unit_wind))
        OptionRow(stringResource(R.string.wind_ms), settings.windUnit == WindUnit.MS) { onWindUnit(WindUnit.MS) }
        OptionRow(stringResource(R.string.wind_kmh), settings.windUnit == WindUnit.KMH) { onWindUnit(WindUnit.KMH) }
        OptionRow(stringResource(R.string.wind_mph), settings.windUnit == WindUnit.MPH) { onWindUnit(WindUnit.MPH) }

        OptionLabel(stringResource(R.string.unit_pressure))
        OptionRow(stringResource(R.string.pressure_mmhg), settings.pressureUnit == PressureUnit.MMHG) {
            onPressureUnit(PressureUnit.MMHG)
        }
        OptionRow(stringResource(R.string.pressure_hpa), settings.pressureUnit == PressureUnit.HPA) {
            onPressureUnit(PressureUnit.HPA)
        }

        OptionLabel(stringResource(R.string.unit_precipitation))
        OptionRow(
            stringResource(R.string.precip_mm),
            settings.precipUnit == PrecipUnit.MM,
        ) { onPrecipUnit(PrecipUnit.MM) }
        OptionRow(stringResource(R.string.precip_inch), settings.precipUnit == PrecipUnit.INCH) {
            onPrecipUnit(PrecipUnit.INCH)
        }

        Section(stringResource(R.string.section_appearance))
        OptionLabel(stringResource(R.string.theme_title))
        OptionRow(stringResource(R.string.theme_system), settings.themeMode == ThemeMode.SYSTEM) {
            onThemeMode(ThemeMode.SYSTEM)
        }
        OptionRow(
            stringResource(R.string.theme_light),
            settings.themeMode == ThemeMode.LIGHT,
        ) { onThemeMode(ThemeMode.LIGHT) }
        OptionRow(
            stringResource(R.string.theme_dark),
            settings.themeMode == ThemeMode.DARK,
        ) { onThemeMode(ThemeMode.DARK) }

        Section(stringResource(R.string.section_language))
        OptionRow(stringResource(R.string.language_system), language == AppLanguage.SYSTEM) {
            onLanguage(AppLanguage.SYSTEM)
        }
        OptionRow(stringResource(R.string.language_english), language == AppLanguage.ENGLISH) {
            onLanguage(AppLanguage.ENGLISH)
        }
        OptionRow(stringResource(R.string.language_russian), language == AppLanguage.RUSSIAN) {
            onLanguage(AppLanguage.RUSSIAN)
        }

        Section(stringResource(R.string.section_refresh))
        listOf(15, 30, 60, 180).forEach { minutes ->
            val label =
                stringResource(
                    when (minutes) {
                        15 -> R.string.refresh_15
                        30 -> R.string.refresh_30
                        60 -> R.string.refresh_60
                        else -> R.string.refresh_180
                    },
                )
            OptionRow(label, settings.refreshIntervalMinutes == minutes) { onRefreshInterval(minutes) }
        }

        Section(stringResource(R.string.section_notifications))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.notifications_enable), style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(R.string.notifications_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = settings.notificationsEnabled,
                onCheckedChange = { enabled ->
                    if (!enabled) {
                        permissionDenied = false
                        onNotificationsEnabled(false)
                    } else {
                        val permissionGranted =
                            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                ) == PackageManager.PERMISSION_GRANTED
                        if (permissionGranted) {
                            permissionDenied = false
                            onNotificationsEnabled(true)
                        } else {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                },
            )
        }
        if (permissionDenied) {
            Text(
                text = stringResource(R.string.notification_permission_denied),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Section(stringResource(R.string.section_sources))
        Text(stringResource(R.string.sources_text), style = MaterialTheme.typography.bodyMedium)

        Section(stringResource(R.string.section_about))
        Text(stringResource(R.string.about_text), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.version_format, appVersion(context)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(8.dp))
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun OptionLabel(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun OptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .selectable(selected = selected, onClick = onClick)
                .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(
            text = label,
            modifier = Modifier.padding(start = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

private fun appVersion(context: android.content.Context): String =
    runCatching {
        val packageInfo =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
        packageInfo.versionName ?: "0.1.0"
    }.getOrDefault("0.1.0")
