package dev.sapphiron.weather.domain.model

import java.time.Duration
import java.time.Instant

enum class Freshness {
    FRESH,
    STALE,
    OLD,
    ;

    companion object {
        fun of(
            fetchedAt: Instant,
            now: Instant,
        ): Freshness {
            val age = Duration.between(fetchedAt, now)
            return when {
                age <= Duration.ofHours(1) -> FRESH
                age <= Duration.ofHours(6) -> STALE
                else -> OLD
            }
        }
    }
}
