package dev.sapphiron.weather.domain.provider

fun interface LanguageProvider {
    fun currentLanguage(): String
}
