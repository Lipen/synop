package dev.sapphiron.weather.domain.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionTest {
    @Test
    fun comparesMajorMinorAndPatch() {
        assertTrue(isNewerVersion("0.2.0", "0.1.0"))
        assertTrue(isNewerVersion("0.1.10", "0.1.2"))
        assertTrue(isNewerVersion("1.0.0", "0.9.9"))
        assertFalse(isNewerVersion("0.1.0", "0.1.0"))
        assertFalse(isNewerVersion("0.1.0", "0.2.0"))
        assertFalse(isNewerVersion("0.1.2", "0.1.10"))
    }

    @Test
    fun ignoresTagPrefixAndDevSuffix() {
        assertTrue(isNewerVersion("v0.2.0", "0.1.0-dev"))
        assertFalse(isNewerVersion("0.1.0", "0.1.0-dev"))
    }

    @Test
    fun rejectsUnparseableVersions() {
        assertFalse(isNewerVersion("latest", "0.1.0"))
        assertFalse(isNewerVersion("0.2", "0.1.0"))
        assertFalse(isNewerVersion("0.2.0", "dev"))
    }
}
