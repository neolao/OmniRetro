package dev.neolao.omniretro.gamepad

import dev.neolao.omniretro.touch.PadButton
import org.junit.Assert.assertEquals
import org.junit.Test

class RowOpensTest {
    @Test
    fun `a game button and Pause open the capture directly`() {
        assertEquals(RowOpens.Capture, rowOpens(Role.Game(PadButton.A)))
        assertEquals(RowOpens.Capture, rowOpens(Role.Pause))
    }

    @Test
    fun `a shortcut that may be none opens the choice first`() {
        assertEquals(RowOpens.Choice, rowOpens(Role.FastForward))
        assertEquals(RowOpens.Choice, rowOpens(Role.Rewind))
        assertEquals(RowOpens.Choice, rowOpens(Role.DsScreen))
    }
}
