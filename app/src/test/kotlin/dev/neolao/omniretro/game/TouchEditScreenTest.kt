package dev.neolao.omniretro.game

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class TouchEditScreenTest {
    @Test
    fun `an English percentage has no space before the sign`() {
        assertEquals("50%", percentText(0.5f, Locale.US))
    }

    @Test
    fun `a French percentage has a no-break space before the sign`() {
        assertEquals("50\u00A0%", percentText(0.5f, Locale.FRENCH))
    }

    @Test
    fun `a size above full is not capped`() {
        assertEquals("150%", percentText(1.5f, Locale.US))
    }
}
