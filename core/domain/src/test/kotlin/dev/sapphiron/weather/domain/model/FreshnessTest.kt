package dev.sapphiron.weather.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant

class FreshnessTest {
    private val now = Instant.parse("2027-01-01T12:00:00Z")

    @Test
    fun classifiesFreshDataUpToOneHour() {
        assertEquals(Freshness.FRESH, Freshness.of(now, now))
        assertEquals(Freshness.FRESH, Freshness.of(now.minus(Duration.ofMinutes(60)), now))
    }

    @Test
    fun classifiesStaleDataFromOneToSixHours() {
        assertEquals(Freshness.STALE, Freshness.of(now.minus(Duration.ofMinutes(61)), now))
        assertEquals(Freshness.STALE, Freshness.of(now.minus(Duration.ofHours(6)), now))
    }

    @Test
    fun classifiesOldDataAfterSixHours() {
        assertEquals(Freshness.OLD, Freshness.of(now.minus(Duration.ofHours(6).plusSeconds(1)), now))
    }
}
