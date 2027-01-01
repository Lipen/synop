package dev.sapphiron.weather.feature.locations

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.sapphiron.weather.domain.model.CoordinateError
import dev.sapphiron.weather.domain.model.CoordinateParseResult
import dev.sapphiron.weather.domain.model.Location
import dev.sapphiron.weather.domain.model.LocationSearchResult
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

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
    val scope = rememberCoroutineScope()
    var permissionMessage by remember { mutableStateOf<Int?>(null) }

    fun loadCurrentLocation() {
        scope.launch {
            val coordinates = getCoarseLocation(context)
            if (coordinates == null) {
                permissionMessage = R.string.location_unavailable
            } else {
                permissionMessage = null
                onAddCurrentLocation(coordinates.first, coordinates.second)
            }
        }
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                loadCurrentLocation()
            } else {
                permissionMessage = R.string.location_permission_denied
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

        FilledTonalButton(
            onClick = {
                val granted =
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    loadCurrentLocation()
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
            Text(
                text = stringResource(R.string.use_my_location),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
        permissionMessage?.let { message ->
            Text(
                text = stringResource(message),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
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
                SearchResultRow(result = result, onClick = { onAddSearchResult(result) })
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

@Composable
private fun LocationRow(
    location: Location,
    onSetPrimary: () -> Unit,
    onRemove: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    val isPrimary = location.isPrimary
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
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(containerColor)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
                    shape = shape,
                ).clickable(enabled = !isPrimary, onClick = onSetPrimary)
                .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = isPrimary,
            onClick = onSetPrimary,
            enabled = !isPrimary,
        )
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .padding(start = 4.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text =
                    if (location.id == "current") {
                        stringResource(R.string.my_location)
                    } else {
                        location.name
                    },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
            )
            val subtitle =
                listOfNotNull(location.admin1, location.country)
                    .distinct()
                    .joinToString(", ")
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor,
                )
            }
            if (isPrimary) {
                Text(
                    text = stringResource(R.string.primary_location),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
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
            val subtitle =
                listOfNotNull(result.admin1, result.country)
                    .distinct()
                    .joinToString(", ")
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
