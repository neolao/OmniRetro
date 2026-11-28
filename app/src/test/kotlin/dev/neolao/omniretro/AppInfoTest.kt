package dev.neolao.omniretro

import org.junit.Assert.assertEquals
import org.junit.Test

class AppInfoTest {
    @Test
    fun `app name is OmniRetro`() {
        assertEquals("OmniRetro", AppInfo.NAME)
    }
}
