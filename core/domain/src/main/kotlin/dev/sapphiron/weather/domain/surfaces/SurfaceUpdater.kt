package dev.sapphiron.weather.domain.surfaces

interface SurfaceUpdater {
    suspend fun updateAll()

    suspend fun rescheduleRefresh(intervalMinutes: Int)
}
