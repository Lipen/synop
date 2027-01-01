package dev.sapphiron.weather.feature.weather

import org.junit.Assert.assertEquals
import org.junit.Test

class UvTest {
    @Test
    fun uvValueRoundsAndClampsNegativeToZero() {
        assertEquals("0", uvValue(0.0))
        assertEquals("0", uvValue(0.4))
        assertEquals("3", uvValue(2.6))
        assertEquals("11", uvValue(10.5))
        assertEquals("0", uvValue(-1.0))
    }

    @Test
    fun uvLevelFollowsRoundedIndexThresholds() {
        assertEquals(UvLevel.LOW, uvLevel(0.0))
        assertEquals(UvLevel.LOW, uvLevel(2.4))
        assertEquals(UvLevel.MODERATE, uvLevel(2.5))
        assertEquals(UvLevel.MODERATE, uvLevel(5.4))
        assertEquals(UvLevel.HIGH, uvLevel(5.5))
        assertEquals(UvLevel.HIGH, uvLevel(7.4))
        assertEquals(UvLevel.VERY_HIGH, uvLevel(7.5))
        assertEquals(UvLevel.VERY_HIGH, uvLevel(10.4))
        assertEquals(UvLevel.EXTREME, uvLevel(10.5))
        assertEquals(UvLevel.EXTREME, uvLevel(15.0))
    }
}
