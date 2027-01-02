package dev.sapphiron.weather

import android.content.Intent
import java.time.LocalDate

sealed interface WidgetDeepLink {
    data object Home : WidgetDeepLink

    data object Update : WidgetDeepLink

    data class Hour(
        val epochMillis: Long,
    ) : WidgetDeepLink

    data class Day(
        val date: String,
    ) : WidgetDeepLink
}

fun parseWidgetDeepLink(intent: Intent?): WidgetDeepLink? {
    val uri = intent?.data ?: return null
    if (uri.scheme != "weather") return null
    return when (uri.host) {
        "home" -> {
            val rawHour = uri.getQueryParameter("hour")
            if (rawHour == null) {
                WidgetDeepLink.Home
            } else {
                rawHour.toLongOrNull()?.let { WidgetDeepLink.Hour(it) }
            }
        }

        "update" -> {
            WidgetDeepLink.Update
        }

        "day" -> {
            uri
                .getQueryParameter("date")
                ?.takeIf { value -> runCatching { LocalDate.parse(value) }.isSuccess }
                ?.let { WidgetDeepLink.Day(it) }
        }

        else -> {
            null
        }
    }
}
