package dev.sapphiron.weather.feature.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.sapphiron.weather.core.ui.AppLanguage
import dev.sapphiron.weather.core.ui.AppLocale
import dev.sapphiron.weather.core.ui.appVersion
import dev.sapphiron.weather.designsystem.SynopIcons
import dev.sapphiron.weather.designsystem.SynopPageHeader
import dev.sapphiron.weather.domain.repository.DataError
import dev.sapphiron.weather.domain.settings.PrecipUnit
import dev.sapphiron.weather.domain.settings.PressureUnit
import dev.sapphiron.weather.domain.settings.Settings
import dev.sapphiron.weather.domain.settings.TemperatureUnit
import dev.sapphiron.weather.domain.settings.ThemeMode
import dev.sapphiron.weather.domain.settings.WindUnit
import dev.sapphiron.weather.domain.update.AppUpdate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.compose.koinViewModel
import java.io.File
import kotlin.math.roundToInt
import android.provider.Settings as AndroidSettings

@Composable
fun SettingsRoute(
    onBack: () -> Unit = {},
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val version = remember(context) { appVersion(context) }
    val isDebugPackage = remember(context) { context.packageName.endsWith(".debug") }
    LaunchedEffect(version) {
        if (!isDebugPackage) {
            viewModel.checkForUpdates(version, force = false)
        }
    }
    SettingsScreen(
        onBack = onBack,
        settings = settings,
        language = language,
        version = version,
        updateState = updateState,
        onCheckUpdates = { viewModel.checkForUpdates(version) },
        onDownloadUpdate = viewModel::downloadUpdate,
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
    onBack: () -> Unit = {},
    language: AppLanguage,
    version: String = "",
    updateState: UpdateUiState = UpdateUiState.Idle,
    onCheckUpdates: () -> Unit = {},
    onDownloadUpdate: (AppUpdate) -> Unit = {},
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
    val isDebugPackage = remember(context) { context.packageName.endsWith(".debug") }
    var permissionDenied by remember { mutableStateOf(false) }
    var notificationsAllowed by remember { mutableStateOf(hasPostNotificationPermission(context)) }
    var canInstallPackages by remember { mutableStateOf(context.packageManager.canRequestPackageInstalls()) }
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(Unit) {
        canInstallPackages = context.packageManager.canRequestPackageInstalls()
        notificationsAllowed = hasPostNotificationPermission(context)
        onPauseOrDispose { }
    }

    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            notificationsAllowed = granted
            if (granted) {
                permissionDenied = false
                onNotificationsEnabled(true)
            } else {
                permissionDenied = true
            }
        }
    val updateNotificationPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            notificationsAllowed = granted
        }

    val systemName = AppLocale.systemLanguageName()
    val systemSubtitle =
        if (AppLocale.systemLanguageSupported()) {
            stringResource(R.string.language_system_detected, systemName)
        } else {
            stringResource(R.string.language_system_unsupported, systemName)
        }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SynopPageHeader(
            title = stringResource(R.string.settings_title),
            subtitle = stringResource(R.string.settings_subtitle),
            onBack = onBack,
        )

        SettingsCard {
            SettingsSectionTitle(stringResource(R.string.section_units))
            SegmentedField(
                label = stringResource(R.string.unit_temperature),
                options =
                    listOf(
                        TemperatureUnit.CELSIUS to stringResource(R.string.temperature_celsius),
                        TemperatureUnit.FAHRENHEIT to stringResource(R.string.temperature_fahrenheit),
                    ),
                selected = settings.temperatureUnit,
                onSelect = onTemperatureUnit,
            )
            SegmentedField(
                label = stringResource(R.string.unit_wind),
                options =
                    listOf(
                        WindUnit.MS to stringResource(R.string.wind_ms),
                        WindUnit.KMH to stringResource(R.string.wind_kmh),
                        WindUnit.MPH to stringResource(R.string.wind_mph),
                    ),
                selected = settings.windUnit,
                onSelect = onWindUnit,
            )
            SegmentedField(
                label = stringResource(R.string.unit_pressure),
                options =
                    listOf(
                        PressureUnit.MMHG to stringResource(R.string.pressure_mmhg),
                        PressureUnit.HPA to stringResource(R.string.pressure_hpa),
                    ),
                selected = settings.pressureUnit,
                onSelect = onPressureUnit,
            )
            SegmentedField(
                label = stringResource(R.string.unit_precipitation),
                options =
                    listOf(
                        PrecipUnit.MM to stringResource(R.string.precip_mm),
                        PrecipUnit.INCH to stringResource(R.string.precip_inch),
                    ),
                selected = settings.precipUnit,
                onSelect = onPrecipUnit,
            )
        }

        SettingsCard {
            SettingsSectionTitle(stringResource(R.string.section_appearance))
            SegmentedField(
                label = stringResource(R.string.theme_title),
                options =
                    listOf(
                        ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                        ThemeMode.LIGHT to stringResource(R.string.theme_light),
                        ThemeMode.DARK to stringResource(R.string.theme_dark),
                    ),
                selected = settings.themeMode,
                onSelect = onThemeMode,
            )
        }

        SettingsCard {
            SettingsSectionTitle(stringResource(R.string.section_language))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LanguageOption(
                    title = stringResource(R.string.language_system),
                    subtitle = systemSubtitle,
                    selected = language == AppLanguage.SYSTEM,
                    onClick = { onLanguage(AppLanguage.SYSTEM) },
                )
                LanguageOption(
                    title = stringResource(R.string.language_english),
                    subtitle = null,
                    selected = language == AppLanguage.ENGLISH,
                    onClick = { onLanguage(AppLanguage.ENGLISH) },
                )
                LanguageOption(
                    title = stringResource(R.string.language_russian),
                    subtitle = null,
                    selected = language == AppLanguage.RUSSIAN,
                    onClick = { onLanguage(AppLanguage.RUSSIAN) },
                )
            }
        }

        SettingsCard {
            SettingsSectionTitle(stringResource(R.string.section_refresh))
            SegmentedField(
                options =
                    listOf(
                        30 to stringResource(R.string.refresh_30),
                        60 to stringResource(R.string.refresh_60),
                        180 to stringResource(R.string.refresh_180),
                    ),
                selected = settings.refreshIntervalMinutes,
                onSelect = onRefreshInterval,
            )
            Text(
                text = stringResource(R.string.refresh_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val notificationsLabel = stringResource(R.string.notifications_enable)
        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = notificationsLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.notifications_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = settings.notificationsEnabled,
                    modifier =
                        Modifier.semantics {
                            contentDescription = notificationsLabel
                        },
                    onCheckedChange = { enabled ->
                        if (!enabled) {
                            permissionDenied = false
                            onNotificationsEnabled(false)
                        } else {
                            if (hasPostNotificationPermission(context)) {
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
        }

        SettingsCard {
            SettingsSectionTitle(stringResource(R.string.section_sources))
            Text(
                text = stringResource(R.string.sources_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SettingsCard {
            SettingsSectionTitle(stringResource(R.string.section_about))
            Text(
                text = stringResource(R.string.about_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val uriHandler = LocalUriHandler.current
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button) { uriHandler.openUri(GITHUB_URL) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = SynopIcons.GitHub,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.about_github_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.about_github_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = SynopIcons.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (isDebugPackage) {
                Text(
                    text = stringResource(R.string.updates_debug_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                UpdateControls(
                    updateState = updateState,
                    canInstallPackages = canInstallPackages,
                    notificationsAllowed = notificationsAllowed,
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            updateNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onCheckUpdates = onCheckUpdates,
                    onDownloadUpdate = onDownloadUpdate,
                    onInstall = { apk ->
                        scope.launch(Dispatchers.IO) {
                            val failed = runCatching { installApk(context, apk) }.isFailure
                            if (failed) {
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, R.string.update_install_failed, Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    },
                    onOpenInstallPermission = {
                        val intent =
                            Intent(
                                AndroidSettings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                "package:${context.packageName}".toUri(),
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    },
                )
            }
            Text(
                text = stringResource(R.string.version_format, version),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
private fun UpdateControls(
    updateState: UpdateUiState,
    canInstallPackages: Boolean,
    notificationsAllowed: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: (AppUpdate) -> Unit,
    onInstall: (File) -> Unit,
    onOpenInstallPermission: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.updates_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            val busy = updateState is UpdateUiState.Checking || updateState is UpdateUiState.Downloading
            TextButton(onClick = onCheckUpdates, enabled = !busy) {
                Text(stringResource(R.string.updates_check))
            }
        }
        Text(
            text = stringResource(R.string.updates_background_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!notificationsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            TextButton(onClick = onRequestNotificationPermission) {
                Text(stringResource(R.string.updates_enable_notifications))
            }
        }
        when (updateState) {
            UpdateUiState.Idle -> {
                Unit
            }

            UpdateUiState.Checking -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        text = stringResource(R.string.updates_checking),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            UpdateUiState.UpToDate -> {
                Text(
                    text = stringResource(R.string.updates_up_to_date),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            is UpdateUiState.Available -> {
                Text(
                    text = stringResource(R.string.updates_available, updateState.update.version),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(onClick = { onDownloadUpdate(updateState.update) }) {
                    Text(stringResource(R.string.updates_download))
                }
            }

            is UpdateUiState.Downloading -> {
                LinearProgressIndicator(
                    progress = { updateState.progress },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text =
                        stringResource(
                            R.string.updates_downloading,
                            (updateState.progress * 100).roundToInt(),
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            is UpdateUiState.Ready -> {
                Text(
                    text = stringResource(R.string.updates_ready, updateState.update.version),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (canInstallPackages) {
                    Button(onClick = { onInstall(updateState.apk) }) {
                        Text(stringResource(R.string.updates_install))
                    }
                } else {
                    Text(
                        text = stringResource(R.string.updates_permission_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = onOpenInstallPermission) {
                        Text(stringResource(R.string.updates_permission_action))
                    }
                }
            }

            is UpdateUiState.Failed -> {
                Text(
                    text =
                        stringResource(
                            when (updateState.error) {
                                DataError.Network, DataError.Timeout -> R.string.updates_error_network
                                DataError.RateLimited -> R.string.updates_error_rate_limited
                                DataError.Malformed -> R.string.updates_error_corrupt
                                else -> R.string.updates_error_generic
                            },
                        ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun <T> SegmentedField(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    label: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        label?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEach { (value, text) ->
                val isSelected = value == selected
                val containerColor by animateColorAsState(
                    targetValue =
                        if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                        },
                    label = "segmentColor",
                )
                val contentColor =
                    if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(containerColor)
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { onSelect(value) },
                            ).padding(horizontal = 6.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        color = contentColor,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageOption(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val containerColor by animateColorAsState(
        targetValue =
            if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
            } else {
                Color.Transparent
            },
        label = "languageColor",
    )
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(containerColor)
                .selectable(
                    selected = selected,
                    role = Role.RadioButton,
                    onClick = onClick,
                ).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color =
                        if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )
            }
        }
        RadioButton(selected = selected, onClick = null)
    }
}

private const val GITHUB_URL = "https://github.com/Lipen/synop"

private fun hasPostNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
