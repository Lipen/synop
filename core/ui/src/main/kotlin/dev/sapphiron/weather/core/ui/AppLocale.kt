package dev.sapphiron.weather.core.ui

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import dev.sapphiron.weather.domain.provider.LanguageProvider
import java.util.Locale

enum class AppLanguage {
    SYSTEM,
    ENGLISH,
    RUSSIAN,
}

object AppLocale : LanguageProvider {
    const val ENGLISH_TAG = "en"
    const val RUSSIAN_TAG = "ru"

    private val supported = setOf(ENGLISH_TAG, RUSSIAN_TAG)

    override fun currentLanguage(): String {
        val code = locale().language.lowercase(Locale.ROOT)
        return if (code in supported) code else ENGLISH_TAG
    }

    fun currentOption(): AppLanguage {
        val locales = AppCompatDelegate.getApplicationLocales()
        if (locales.isEmpty) {
            return AppLanguage.SYSTEM
        }
        return when (locales[0]?.language) {
            RUSSIAN_TAG -> AppLanguage.RUSSIAN
            ENGLISH_TAG -> AppLanguage.ENGLISH
            else -> AppLanguage.SYSTEM
        }
    }

    fun apply(language: AppLanguage) {
        val locales =
            when (language) {
                AppLanguage.SYSTEM -> LocaleListCompat.getEmptyLocaleList()
                AppLanguage.ENGLISH -> LocaleListCompat.forLanguageTags(ENGLISH_TAG)
                AppLanguage.RUSSIAN -> LocaleListCompat.forLanguageTags(RUSSIAN_TAG)
            }
        AppCompatDelegate.setApplicationLocales(locales)
    }

    fun locale(): Locale {
        val appLocales = AppCompatDelegate.getApplicationLocales()
        if (!appLocales.isEmpty) {
            return appLocales[0] ?: Locale.ENGLISH
        }
        val systemLocales = Resources.getSystem().configuration.locales
        return if (systemLocales.isEmpty) Locale.getDefault() else systemLocales[0]
    }

    fun localizedContext(context: Context): Context {
        val appLocales = AppCompatDelegate.getApplicationLocales()
        if (appLocales.isEmpty) {
            return context
        }
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocales(LocaleList.forLanguageTags(appLocales.toLanguageTags()))
        return context.createConfigurationContext(configuration)
    }
}
