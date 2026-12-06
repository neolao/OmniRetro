package dev.neolao.omniretro.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionTest {
    @Test
    fun `parses a tag with the v prefix`() {
        assertEquals(Version(0, 3, 12), Version.parse("v0.3.12"))
    }

    @Test
    fun `parses a number without the prefix`() {
        assertEquals(Version(1, 0, 0), Version.parse("1.0.0"))
    }

    @Test
    fun `rejects a pre-release suffix`() {
        assertNull(Version.parse("v0.3.0-rc.1"))
    }

    @Test
    fun `rejects a missing or extra part`() {
        assertNull(Version.parse("v0.3"))
        assertNull(Version.parse("v0.3.0.1"))
    }

    @Test
    fun `rejects text that is not digits`() {
        assertNull(Version.parse(""))
        assertNull(Version.parse("latest"))
        assertNull(Version.parse("v1.x.0"))
        assertNull(Version.parse("v-1.0.0"))
        assertNull(Version.parse(" v1.0.0"))
    }

    @Test
    fun `rejects a part too large for an int`() {
        assertNull(Version.parse("v99999999999.0.0"))
    }

    @Test
    fun `compares parts as numbers not as text`() {
        assertTrue(Version(0, 10, 0) > Version(0, 9, 9))
        assertTrue(Version(1, 0, 0) > Version(0, 99, 99))
        assertTrue(Version(0, 0, 10) > Version(0, 0, 9))
    }

    @Test
    fun `prints major minor patch`() {
        assertEquals("0.3.12", Version(0, 3, 12).toString())
    }
}
