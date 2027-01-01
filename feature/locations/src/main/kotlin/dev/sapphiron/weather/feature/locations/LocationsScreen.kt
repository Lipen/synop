package dev.sapphiron.weather.feature.locations

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.sapphiron.weather.core.ui.LocationModeIcon
import dev.sapphiron.weather.core.ui.WeatherFormat
import dev.sapphiron.weather.domain.model.CoordinateError
import dev.sapphiron.weather.domain.model.CoordinateParseResult
import dev.sapphiron.weather.domain.model.Location
import dev.sapphiron.weather.domain.model.LocationSearchResult
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

private fun openAppSettings(context: Context) {
    val intent =
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            "package:${context.packageName}".toUri(),
        )
    if (context !is Activity) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

@Composable
fun LocationsRoute(viewModel: LocationsViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LocationsScreen(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onClearSearch = viewModel::clearSearch,
        onAddSearchResult = viewModel::addSearchResult,
        onAddCurrentLocation = viewModel::addCurrentLocation,
        onSetPrimary = viewModel::setPrimary,
        onRemove = viewModel::remove,
    )
}

@Composable
fun LocationsScreen(
    state: LocationsUiState,
    onQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onAddSearchResult: (LocationSearchResult) -> Unit,
    onAddCurrentLocation: (Double, Double) -> Unit,
    onSetPrimary: (Location) -> Unit,
    onRemove: (Location) -> Unit,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var permissionMessage by remember { mutableStateOf<Int?>(null) }
    var permissionBlocked by remember { mutableStateOf(false) }
    var isLocating by remember { mutableStateOf(false) }

    fun loadCurrentLocation() {
        if (isLocating) {
            return
        }
        scope.launch {
            isLocating = true
            try {
                val coordinates = getCoarseLocation(context)
                if (coordinates == null) {
                    permissionMessage = R.string.location_unavailable
                } else {
                    permissionMessage = null
                    onAddCurrentLocation(coordinates.first, coordinates.second)
                }
            } finally {
                isLocating = false
            }
        }
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                permissionBlocked = false
                permissionMessage = null
                loadCurrentLocation()
            } else {
                permissionMessage = R.string.location_permission_denied
                val activity = context.findActivity()
                permissionBlocked =
                    activity != null &&
                    !ActivityCompat.shouldShowRequestPermissionRationale(
                        activity,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    )
            }
        }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.locations_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.locations_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        state.locations.firstOrNull { it.isPrimary }?.let { active ->
            ActiveLocationCard(location = active)
        }

        val hasDeviceLocation = state.locations.any { it.id == "current" }
        FilledTonalButton(
            onClick = {
                if (isLocating) {
                    return@FilledTonalButton
                }
                val granted =
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    permissionBlocked = false
                    permissionMessage = null
                    loadCurrentLocation()
                } else if (permissionBlocked) {
                    openAppSettings(context)
                } else {
                    permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }
            },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
        ) {
            if (isLocating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = LocalContentColor.current,
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.locating),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            } else {
                Text(
                    text =
                        stringResource(
                            if (hasDeviceLocation) {
                                R.string.refresh_my_location
                            } else {
                                R.string.use_my_location
                            },
                        ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        permissionMessage?.let { message ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(message),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                if (permissionBlocked) {
                    TextButton(onClick = { openAppSettings(context) }) {
                        Text(stringResource(R.string.location_permission_settings))
                    }
                }
            }
        }

        if (state.locations.isNotEmpty()) {
            Text(
                text = stringResource(R.string.saved_places_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.locations.forEach { location ->
                    LocationRow(
                        location = location,
                        onSetPrimary = { onSetPrimary(location) },
                        onRemove = { onRemove(location) },
                    )
                }
            }
        }

        Spacer(Modifier.height(2.dp))
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            label = { Text(stringResource(R.string.search_hint)) },
            supportingText = { Text(stringResource(R.string.coordinates_hint)) },
            trailingIcon =
                if (state.query.isNotEmpty()) {
                    {
                        val clearColor = MaterialTheme.colorScheme.onSurfaceVariant
                        val clearDescription = stringResource(R.string.clear_search)
                        IconButton(
                            onClick = onClearSearch,
                            modifier =
                                Modifier.semantics {
                                    contentDescription = clearDescription
                                },
                        ) {
                            Canvas(modifier = Modifier.size(18.dp)) {
                                val strokeWidth = 2.dp.toPx()
                                drawLine(
                                    color = clearColor,
                                    start = Offset(size.width * 0.25f, size.height * 0.25f),
                                    end = Offset(size.width * 0.75f, size.height * 0.75f),
                                    strokeWidth = strokeWidth,
                                    cap = StrokeCap.Round,
                                )
                                drawLine(
                                    color = clearColor,
                                    start = Offset(size.width * 0.75f, size.height * 0.25f),
                                    end = Offset(size.width * 0.25f, size.height * 0.75f),
                                    strokeWidth = strokeWidth,
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                    }
                } else {
                    null
                },
        )
        CoordinateFeedback(state.coordinateInput)
        if (state.isSearching) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text(
                    text = stringResource(R.string.searching),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        state.searchError?.let {
            Text(
                text = stringResource(R.string.search_failed),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (!state.isSearching && state.searchError == null && state.query.trim().length >= 2 &&
            state.results.isEmpty() && state.coordinateInput !is CoordinateParseResult.Invalid
        ) {
            Text(
                text = stringResource(R.string.no_search_results),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.results.forEach { result ->
                SearchResultRow(
                    result = result,
                    onClick = {
                        focusManager.clearFocus()
                        onAddSearchResult(result)
                    },
                )
            }
        }
        Text(
            text = stringResource(R.string.geocoding_attribution),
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

@Composable
private fun CoordinateFeedback(input: CoordinateParseResult) {
    when (input) {
        CoordinateParseResult.NotCoordinates -> {
            Unit
        }

        is CoordinateParseResult.Parsed -> {
            FeedbackBanner(
                text = stringResource(R.string.coordinates_parsed, input.latitude, input.longitude),
                container = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f),
                content = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }

        is CoordinateParseResult.Invalid -> {
            val incomplete = input.error == CoordinateError.INCOMPLETE
            FeedbackBanner(
                text = stringResource(input.error.messageRes()),
                container =
                    if (incomplete) {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
                    },
                content =
                    if (incomplete) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    },
            )
        }
    }
}

@Composable
private fun FeedbackBanner(
    text: String,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = container,
        contentColor = content,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

private fun CoordinateError.messageRes(): Int =
    when (this) {
        CoordinateError.INCOMPLETE -> R.string.coordinates_error_incomplete
        CoordinateError.INVALID_FORMAT -> R.string.coordinates_error_invalid_format
        CoordinateError.LATITUDE_OUT_OF_RANGE -> R.string.coordinates_error_latitude
        CoordinateError.LONGITUDE_OUT_OF_RANGE -> R.string.coordinates_error_longitude
        CoordinateError.CONTRADICTING_HEMISPHERE -> R.string.coordinates_error_hemisphere
        CoordinateError.SAME_AXIS -> R.string.coordinates_error_same_axis
    }

private fun locationSubtitle(
    name: String,
    admin1: String?,
    country: String?,
): String =
    listOfNotNull(admin1, country)
        .filterNot { it.equals(name, ignoreCase = true) }
        .distinct()
        .joinToString(", ")

@Composable
private fun locationModeLabel(isCurrent: Boolean): String =
    stringResource(
        if (isCurrent) {
            R.string.location_mode_device
        } else {
            R.string.location_mode_fixed
        },
    )

@Composable
private fun ActiveLocationCard(location: Location) {
    val context = LocalContext.current
    val isCurrent = location.id == "current"
    val title =
        if (isCurrent) {
            stringResource(R.string.my_location)
        } else {
            location.name
        }
    val subtitle = locationSubtitle(location.name, location.admin1, location.country)
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f),
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                LocationModeIcon(
                    isCurrent = isCurrent,
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.active_location_title),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = WeatherFormat.coordinates(context, location.latitude, location.longitude),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
                )
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                    )
                }
                Text(
                    text = locationModeLabel(isCurrent),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun LocationRow(
    location: Location,
    onSetPrimary: () -> Unit,
    onRemove: () -> Unit,
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(20.dp)
    val isPrimary = location.isPrimary
    val isCurrent = location.id == "current"
    val containerColor =
        if (isPrimary) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        }
    val contentColor =
        if (isPrimary) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    val subtitleColor =
        if (isPrimary) {
            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    val iconContainerColor =
        if (isPrimary) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(containerColor)
                .border(
                    width = 1.dp,
                    color =
                        if (isPrimary) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                        },
                    shape = shape,
                ).selectable(
                    selected = isPrimary,
                    enabled = !isPrimary,
                    role = Role.RadioButton,
                    onClick = onSetPrimary,
                ).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconContainerColor),
            contentAlignment = Alignment.Center,
        ) {
            LocationModeIcon(
                isCurrent = isCurrent,
                modifier = Modifier.size(20.dp),
                tint =
                    if (isPrimary) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text =
                    if (isCurrent) {
                        stringResource(R.string.my_location)
                    } else {
                        location.name
                    },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
            )
            Text(
                text = WeatherFormat.coordinates(context, location.latitude, location.longitude),
                style = MaterialTheme.typography.bodySmall,
                color = subtitleColor,
            )
            val subtitle = locationSubtitle(location.name, location.admin1, location.country)
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor,
                )
            }
            if (isPrimary) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Text(
                            text = stringResource(R.string.active_badge),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        text = locationModeLabel(isCurrent),
                        style = MaterialTheme.typography.labelSmall,
                        color = subtitleColor,
                    )
                }
            } else {
                Text(
                    text = locationModeLabel(isCurrent),
                    style = MaterialTheme.typography.labelSmall,
                    color = subtitleColor,
                )
            }
        }
        if (!isPrimary) {
            TextButton(onClick = onRemove) {
                Text(stringResource(R.string.delete_location))
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    result: LocationSearchResult,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
                    shape = shape,
                ).clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = result.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = WeatherFormat.coordinates(context, result.latitude, result.longitude),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val subtitle = locationSubtitle(result.name, result.admin1, result.country)
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = "+",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium,
        )
    }
}
