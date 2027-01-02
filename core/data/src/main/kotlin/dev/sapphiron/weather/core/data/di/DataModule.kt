package dev.sapphiron.weather.core.data.di

import dev.sapphiron.weather.core.data.db.AppDatabase
import dev.sapphiron.weather.core.data.db.buildDatabase
import dev.sapphiron.weather.core.data.network.NominatimReverseGeocodingProvider
import dev.sapphiron.weather.core.data.network.OpenMeteoGeocodingProvider
import dev.sapphiron.weather.core.data.network.OpenMeteoWeatherProvider
import dev.sapphiron.weather.core.data.repository.GitHubUpdateRepository
import dev.sapphiron.weather.core.data.repository.LocationsRepositoryImpl
import dev.sapphiron.weather.core.data.repository.RefreshOrchestrator
import dev.sapphiron.weather.core.data.repository.WeatherRepositoryImpl
import dev.sapphiron.weather.core.data.repository.updatesDataStore
import dev.sapphiron.weather.core.data.settings.SettingsRepositoryImpl
import dev.sapphiron.weather.core.data.settings.settingsDataStore
import dev.sapphiron.weather.domain.provider.GeocodingProvider
import dev.sapphiron.weather.domain.provider.ReverseGeocodingProvider
import dev.sapphiron.weather.domain.provider.WeatherProvider
import dev.sapphiron.weather.domain.repository.LocationsRepository
import dev.sapphiron.weather.domain.repository.WeatherRepository
import dev.sapphiron.weather.domain.settings.SettingsRepository
import dev.sapphiron.weather.domain.update.UpdateRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import java.time.Clock

private const val DATABASE_NAME = "weather.db"

val dataModule =
    module {
        single<Json> {
            Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            }
        }
        single<Clock> { Clock.systemUTC() }

        single { buildDatabase(androidContext(), DATABASE_NAME) }
        single { get<AppDatabase>().weatherDao() }
        single { get<AppDatabase>().locationDao() }
        single { get<AppDatabase>().geocodingCacheDao() }

        single<HttpClient> { createHttpClient(get()) }
        single<WeatherProvider> { OpenMeteoWeatherProvider(get()) }
        single<GeocodingProvider> { OpenMeteoGeocodingProvider(get()) }
        single<ReverseGeocodingProvider> { NominatimReverseGeocodingProvider(get()) }

        single { RefreshOrchestrator(get(), get(), get(), get(), get()) }
        single<WeatherRepository> { WeatherRepositoryImpl(get(), get(), get(), get()) }
        single<LocationsRepository> { LocationsRepositoryImpl(get(), get(), get(), get(), get(), get(), get()) }
        single<SettingsRepository> { SettingsRepositoryImpl(androidContext().settingsDataStore) }
        single<UpdateRepository> {
            GitHubUpdateRepository(
                get(),
                androidContext(),
                androidContext().updatesDataStore,
                get(),
            )
        }
    }

private fun createHttpClient(json: Json): HttpClient =
    HttpClient(OkHttp) {
        expectSuccess = false
        install(ContentNegotiation) {
            json(json)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = REQUEST_TIMEOUT_MILLIS
            connectTimeoutMillis = REQUEST_TIMEOUT_MILLIS
            socketTimeoutMillis = REQUEST_TIMEOUT_MILLIS
        }
    }

private const val REQUEST_TIMEOUT_MILLIS = 10_000L
