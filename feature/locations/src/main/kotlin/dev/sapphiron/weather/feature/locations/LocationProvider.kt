package dev.sapphiron.weather.feature.locations

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

@SuppressLint("MissingPermission")
suspend fun getCoarseLocation(context: Context): Pair<Double, Double>? {
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers =
        listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .filter { provider -> runCatching { locationManager.isProviderEnabled(provider) }.getOrDefault(false) }
    val lastKnown =
        listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        ).mapNotNull { candidate ->
            runCatching { locationManager.getLastKnownLocation(candidate) }.getOrNull()
        }.maxByOrNull { it.time }
    val provider = providers.firstOrNull() ?: return lastKnown?.coordinates()
    val current =
        withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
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
            } else {
                suspendCancellableCoroutine<Location?> { continuation ->
                    val listener =
                        object : LocationListener {
                            override fun onLocationChanged(location: Location) {
                                if (continuation.isActive) {
                                    continuation.resume(location)
                                }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onStatusChanged(
                                provider: String?,
                                status: Int,
                                extras: Bundle?,
                            ) = Unit

                            override fun onProviderEnabled(provider: String) = Unit

                            override fun onProviderDisabled(provider: String) = Unit
                        }
                    continuation.invokeOnCancellation {
                        runCatching { locationManager.removeUpdates(listener) }
                    }
                    try {
                        @Suppress("DEPRECATION")
                        locationManager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                    } catch (e: SecurityException) {
                        if (continuation.isActive) {
                            continuation.resume(null)
                        }
                    }
                }
            }
        }
    return current?.coordinates() ?: lastKnown?.coordinates()
}

private fun Location.coordinates(): Pair<Double, Double> = latitude to longitude

private const val LOCATION_TIMEOUT_MS = 4_000L
