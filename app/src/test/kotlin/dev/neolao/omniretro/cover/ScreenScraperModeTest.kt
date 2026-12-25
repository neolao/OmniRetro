package dev.neolao.omniretro.cover

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScreenScraperModeTest {
    private val developer = ScreenScraperDeveloper("dev", "secret")
    private val account = ScreenScraperAccount("me", "pw")
    private val access = ScreenScraperAccess(developer, account)

    @Test
    fun `reads each stored mode`() {
        for (mode in ScreenScraperMode.entries) {
            assertEquals(mode, screenScraperModeOf(mode.id, null))
        }
    }

    @Test
    fun `an old switch left on gives automatic`() {
        assertEquals(ScreenScraperMode.AUTOMATIC, screenScraperModeOf(null, true))
    }

    @Test
    fun `an old switch left off or absent gives off`() {
        assertEquals(ScreenScraperMode.OFF, screenScraperModeOf(null, false))
        assertEquals(ScreenScraperMode.OFF, screenScraperModeOf(null, null))
    }

    @Test
    fun `a stored mode wins over the old switch`() {
        assertEquals(ScreenScraperMode.OFF, screenScraperModeOf("off", true))
        assertEquals(ScreenScraperMode.ON_DEMAND, screenScraperModeOf("on_demand", true))
    }

    @Test
    fun `an unknown stored mode falls back on the old switch`() {
        assertEquals(ScreenScraperMode.AUTOMATIC, screenScraperModeOf("garbage", true))
        assertEquals(ScreenScraperMode.OFF, screenScraperModeOf("garbage", null))
    }

    @Test
    fun `a search is wanted in on demand and automatic modes`() {
        assertEquals(access, searchAccess(true, ScreenScraperMode.ON_DEMAND, developer, account))
        assertEquals(access, searchAccess(true, ScreenScraperMode.AUTOMATIC, developer, account))
        assertNull(searchAccess(true, ScreenScraperMode.OFF, developer, account))
    }

    @Test
    fun `no access without covers or a developer access in the build`() {
        assertNull(searchAccess(false, ScreenScraperMode.AUTOMATIC, developer, account))
        assertNull(searchAccess(true, ScreenScraperMode.AUTOMATIC, null, account))
        assertNull(automaticAccess(false, ScreenScraperMode.AUTOMATIC, developer, account))
        assertNull(automaticAccess(true, ScreenScraperMode.AUTOMATIC, null, account))
    }

    @Test
    fun `covers are asked without the player only in automatic mode`() {
        assertEquals(access, automaticAccess(true, ScreenScraperMode.AUTOMATIC, developer, account))
        assertNull(automaticAccess(true, ScreenScraperMode.ON_DEMAND, developer, account))
        assertNull(automaticAccess(true, ScreenScraperMode.OFF, developer, account))
    }
}
