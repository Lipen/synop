package dev.sapphiron.weather

import dev.sapphiron.weather.core.ui.AppLocale
import dev.sapphiron.weather.domain.provider.LanguageProvider
import org.koin.dsl.module

val appModule =
    module {
        single<LanguageProvider> { AppLocale }
    }
