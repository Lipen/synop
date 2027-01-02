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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.sapphiron.weather.core.ui.LocationModeIcon
import dev.sapphiron.weather.core.ui.WeatherFormat
import dev.sapphiron.weather.designsystem.SynopPageHeader
import dev.sapphiron.weather.domain.model.CoordinateError
import dev.sapphiron.weather.domain.model.CoordinateParseResult
import dev.sapphiron.weather.domain.model.Location
import dev.sapphiron.weather.domain.model.LocationSearchResult
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private const val CURRENT_LOCATION_ID = "current"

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
fun LocationsRoute(
    onBack: (() -> Unit)? = null,
    viewModel: LocationsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LocationsScreen(
        onBack = onBack,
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
    onBack: (() -> Unit)? = null,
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

    val deviceLocation = state.locations.firstOrNull { it.id == CURRENT_LOCATION_ID }
    val savedPlaces = state.locations.filterNot { it.id == CURRENT_LOCATION_ID }

    val isBusy = isLocating || state.isResolvingLocation

    fun loadCurrentLocation() {
        if (isBusy) {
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

    fun requestLocation() {
        if (isBusy) {
            return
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
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SynopPageHeader(
            title = stringResource(R.string.locations_title),
            onBack = onBack,
        )

        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            placeholder = {
                Text(
                    text = stringResource(R.string.search_hint),
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingIcon =
                if (state.query.isNotEmpty()) {
                    {
                        IconButton(onClick = onClearSearch) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = stringResource(R.string.clear_search),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                } else {
                    null
                },
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                    unfocusedBorderColor = Color.Transparent,
                ),
        )

        CoordinateFeedback(state.coordinateInput)
        if (state.isSearching) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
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
        if (state.results.isNotEmpty()) {
            SearchResultsCard(
                results = state.results,
                onAdd = { result ->
                    focusManager.clearFocus()
                    onAddSearchResult(result)
                },
            )
        }

        DeviceLocationCard(
            location = deviceLocation,
            isLocating = isBusy,
            onActivate = { deviceLocation?.let(onSetPrimary) },
            onLocate = ::requestLocation,
        )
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

        if (savedPlaces.isNotEmpty()) {
            Text(
                text = stringResource(R.string.saved_places_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp),
            )
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    savedPlaces.forEachIndexed { index, location ->
                        if (index > 0) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.10f),
                                modifier = Modifier.padding(start = 54.dp),
                            )
                        }
                        SavedPlaceRow(
                            location = location,
                            isActive = location.isPrimary && deviceLocation?.isPrimary != true,
                            canDelete = savedPlaces.size > 1 || deviceLocation != null,
                            onSelect = { onSetPrimary(location) },
                            onRemove = { onRemove(location) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceLocationCard(
    location: Location?,
    isLocating: Boolean,
    onActivate: () -> Unit,
    onLocate: () -> Unit,
) {
    val context = LocalContext.current
    val isActive = location?.isPrimary == true
    val shape = RoundedCornerShape(24.dp)
    val containerColor =
        if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.56f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        }
    val contentColor =
        if (isActive) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    val borderColor =
        if (isActive) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
        }
    val subtitleColor =
        if (isActive) {
            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    val iconTint =
        if (isActive) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    Surface(
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .clickable(
                    enabled = location != null && !isActive && !isLocating,
                    role = Role.RadioButton,
                    onClick = onActivate,
                ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (isActive) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                                },
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    LocationModeIcon(
                        isCurrent = true,
                        modifier = Modifier.size(22.dp),
                        tint = iconTint,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text =
                            location
                                ?.name
                                ?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.my_location),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (location != null) {
                        Text(
                            text = stringResource(R.string.device_location_caption),
                            style = MaterialTheme.typography.bodySmall,
                            color = subtitleColor,
                        )
                        Text(
                            text = WeatherFormat.coordinates(context, location.latitude, location.longitude),
                            style = MaterialTheme.typography.bodySmall,
                            color = subtitleColor,
                        )
                    }
                }
                RadioIndicator(selected = isActive)
            }

            if (location == null) {
                FilledTonalButton(
                    onClick = onLocate,
                    enabled = !isLocating,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                ) {
                    if (isLocating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = LocalContentColor.current,
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.locating))
                    } else {
                        Text(
                            text = stringResource(R.string.use_my_location),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isActive) {
                        ActiveStatus()
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = onLocate,
                        enabled = !isLocating,
                        modifier = Modifier.height(48.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    ) {
                        if (isLocating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                color = LocalContentColor.current,
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.locating),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.ic_refresh),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.refresh_coordinates),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveStatus() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
        )
        Text(
            text = stringResource(R.string.active_now),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun SavedPlaceRow(
    location: Location,
    isActive: Boolean,
    canDelete: Boolean,
    onSelect: () -> Unit,
    onRemove: () -> Unit,
) {
    val context = LocalContext.current
    val subtitle = locationSubtitle(location.name, location.admin1, location.country)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(
                    if (isActive) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                    } else {
                        Color.Transparent
                    },
                ).selectable(
                    selected = isActive,
                    onClick = onSelect,
                    role = Role.RadioButton,
                ).padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = if (canDelete) 2.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioIndicator(selected = isActive)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = location.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = WeatherFormat.coordinates(context, location.latitude, location.longitude),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isActive) {
                Text(
                    text = stringResource(R.string.active_now),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        if (canDelete) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = stringResource(R.string.delete_location),
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun RadioIndicator(selected: Boolean) {
    val primary = MaterialTheme.colorScheme.primary
    val idle = MaterialTheme.colorScheme.outline
    val dotScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "radioDot",
    )
    Canvas(modifier = Modifier.size(22.dp)) {
        val stroke = 1.8.dp.toPx()
        drawCircle(
            color = if (selected) primary else idle.copy(alpha = 0.7f),
            radius = size.minDimension / 2f - stroke / 2f,
            style = Stroke(width = stroke),
        )
        if (dotScale > 0f) {
            drawCircle(
                color = primary,
                radius = size.minDimension * 0.27f * dotScale,
            )
        }
    }
}

@Composable
private fun SearchResultsCard(
    results: List<LocationSearchResult>,
    onAdd: (LocationSearchResult) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            results.forEachIndexed { index, result ->
                if (index > 0) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.10f),
                        modifier = Modifier.padding(start = 58.dp),
                    )
                }
                SearchResultRow(result = result, onClick = { onAdd(result) })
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
    val subtitle = locationSubtitle(result.name, result.admin1, result.country)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)),
            contentAlignment = Alignment.Center,
        ) {
            LocationModeIcon(
                isCurrent = false,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = result.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = WeatherFormat.coordinates(context, result.latitude, result.longitude),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                maxLines = 1,
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_add),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary,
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
    container: Color,
    content: Color,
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
