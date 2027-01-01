package dev.sapphiron.weather.feature.locations

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

@SuppressLint("MissingPermission")
suspend fun getCoarseLocation(context: Context): Pair<Double, Double>? {
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers =
        listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .filter { provider -> runCatching { locationManager.isProviderEnabled(provider) }.getOrDefault(false) }
    val provider = providers.firstOrNull() ?: return null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val current =
            withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
                suspendCancellableCoroutine<Location?> { continuation ->
                    try {
                        locationManager.getCurrentLocation(provider, null, context.mainExecutor) { location ->
                            if (continuation.isActive) {
                                continuation.resume(location)
                            }
                        }
                    } catch (e: SecurityException) {
                        if (continuation.isActive) {
                            continuation.resume(null)
                        }
                    }
                }
            }
        if (current != null) {
            return current.latitude to current.longitude
        }
    }
    val last =
        providers
            .mapNotNull { candidate -> runCatching { locationManager.getLastKnownLocation(candidate) }.getOrNull() }
            .maxByOrNull { it.time }
    return last?.let { it.latitude to it.longitude }
}

private const val LOCATION_TIMEOUT_MS = 4_000L
