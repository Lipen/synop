package dev.sapphiron.weather.core.ui

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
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
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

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
        return systemLocale()
    }

    fun systemLocale(): Locale {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val manager = appContext?.getSystemService(LocaleManager::class.java)
            val systemLocales = manager?.systemLocales
            if (systemLocales != null && !systemLocales.isEmpty) {
                return systemLocales[0]
            }
        }
        val systemLocales = Resources.getSystem().configuration.locales
        return if (systemLocales.isEmpty) Locale.getDefault() else systemLocales[0]
    }

    fun systemLanguageSupported(): Boolean = systemLocale().language.lowercase(Locale.ROOT) in supported

    fun systemLanguageName(displayLocale: Locale = uiLocale()): String {
        val systemLocale = systemLocale()
        val name = systemLocale.getDisplayLanguage(displayLocale).ifBlank { systemLocale.language }
        return name.replaceFirstChar { if (it.isLowerCase()) it.titlecase(displayLocale) else it.toString() }
    }

    private fun uiLocale(): Locale {
        val appLocales = AppCompatDelegate.getApplicationLocales()
        if (!appLocales.isEmpty) {
            return appLocales[0] ?: Locale.ENGLISH
        }
        val system = systemLocale()
        return if (system.language.lowercase(Locale.ROOT) in supported) system else Locale.ENGLISH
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
