package dev.sapphiron.weather.feature.locations

import dev.sapphiron.weather.domain.model.Location
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocationsFallbackTest {
    private fun location(
        id: String,
        primary: Boolean = false,
    ) = Location(
        id = id,
        name = id,
        country = null,
        admin1 = null,
        latitude = 0.0,
        longitude = 0.0,
        timezone = "UTC",
        isPrimary = primary,
        sortOrder = 0,
    )

    @Test
    fun removingPrimarySavedPlaceFallsBackToDeviceLocation() {
        val current = location("current")
        val removed = location("spb", primary = true)
        val other = location("msk")
        assertEquals(current, nextPrimaryAfterRemoval(listOf(current, removed, other), removed))
    }

    @Test
    fun removingPrimarySavedPlaceWithoutDeviceLocationUsesAnotherPlace() {
        val removed = location("spb", primary = true)
        val other = location("msk")
        assertEquals(other, nextPrimaryAfterRemoval(listOf(removed, other), removed))
    }

    @Test
    fun removingLastPlaceHasNoFallback() {
        val removed = location("spb", primary = true)
        assertNull(nextPrimaryAfterRemoval(listOf(removed), removed))
    }
}
