package dev.sapphiron.weather

import android.app.Application
import dev.sapphiron.weather.core.data.di.dataModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class WeatherApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@WeatherApplication)
            modules(dataModule)
        }
    }
}
