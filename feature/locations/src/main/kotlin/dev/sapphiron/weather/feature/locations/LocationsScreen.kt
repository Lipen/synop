package dev.sapphiron.weather.feature.locations

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.locations_title),
            style = MaterialTheme.typography.headlineSmall,
        )

        OutlinedButton(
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
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.use_my_location))
        }
        permissionMessage?.let { message ->
            Text(
                text = stringResource(message),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        state.locations.forEach { location ->
            LocationRow(
                location = location,
                onSetPrimary = { onSetPrimary(location) },
                onRemove = { onRemove(location) },
            )
        }

        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(stringResource(R.string.search_hint)) },
            supportingText = { Text(stringResource(R.string.coordinates_hint)) },
        )
        CoordinateFeedback(state.coordinateInput)
        if (state.isSearching) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp))
                Text(
                    text = stringResource(R.string.searching),
                    modifier = Modifier.padding(start = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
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
        state.results.forEach { result ->
            SearchResultRow(result = result, onClick = { onAddSearchResult(result) })
        }
        Text(
            text = stringResource(R.string.geocoding_attribution),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
            Text(
                text = stringResource(R.string.coordinates_parsed, input.latitude, input.longitude),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        is CoordinateParseResult.Invalid -> {
            val color =
                if (input.error == CoordinateError.INCOMPLETE) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.error
                }
            Text(
                text = stringResource(input.error.messageRes()),
                style = MaterialTheme.typography.bodySmall,
                color = color,
            )
        }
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
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(enabled = !location.isPrimary, onClick = onSetPrimary)
                .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = location.isPrimary,
            onClick = onSetPrimary,
            enabled = !location.isPrimary,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text =
                    if (location.id == "current") {
                        stringResource(R.string.my_location)
                    } else {
                        location.name
                    },
                style = MaterialTheme.typography.bodyLarge,
            )
            val subtitle =
                listOfNotNull(location.admin1, location.country)
                    .distinct()
                    .joinToString(", ")
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (location.isPrimary) {
                Text(
                    text = stringResource(R.string.primary_location),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        if (!location.isPrimary) {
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
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 8.dp),
    ) {
        Text(text = result.name, style = MaterialTheme.typography.bodyLarge)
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
}
