package dev.neolao.omniretro.game

import dev.neolao.omniretro.settings.FastForwardSpeed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FastForwardTest {
    @Test
    fun `starts off at normal speed`() {
        val start = FastForward(FastForwardSpeed.X3)

        assertFalse(start.on)
        assertEquals(1, start.frameSpeed)
    }

    @Test
    fun `toggling on runs at the chosen speed`() {
        assertEquals(3, FastForward(FastForwardSpeed.X3).toggled().frameSpeed)
        assertEquals(4, FastForward(FastForwardSpeed.X4).toggled().frameSpeed)
    }

    @Test
    fun `toggling twice is back to normal speed`() {
        val back = FastForward(FastForwardSpeed.X4).toggled().toggled()

        assertFalse(back.on)
        assertEquals(1, back.frameSpeed)
    }

    @Test
    fun `a new speed while on takes effect`() {
        val faster = FastForward(FastForwardSpeed.X2).toggled().withSpeed(FastForwardSpeed.X4)

        assertTrue(faster.on)
        assertEquals(4, faster.frameSpeed)
    }

    @Test
    fun `a new speed while off keeps normal speed until toggled`() {
        val chosen = FastForward(FastForwardSpeed.X2).withSpeed(FastForwardSpeed.X3)

        assertEquals(1, chosen.frameSpeed)
        assertEquals(3, chosen.toggled().frameSpeed)
    }
}
