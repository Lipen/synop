package dev.sapphiron.weather.domain.repository

import dev.sapphiron.weather.domain.model.WeatherSnapshot
import kotlinx.coroutines.flow.Flow

interface WeatherRepository {
    fun observeWeather(locationId: String): Flow<WeatherSnapshot?>

    fun observePrimaryWeather(): Flow<WeatherSnapshot?>

    suspend fun refresh(
        locationId: String,
        force: Boolean = false,
    ): RefreshResult
}
