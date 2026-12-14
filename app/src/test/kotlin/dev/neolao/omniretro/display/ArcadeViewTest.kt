package dev.neolao.omniretro.display

import dev.neolao.omniretro.library.ArcadeGame
import dev.neolao.omniretro.rom.GameSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private fun game(
    width: Int,
    height: Int,
    vertical: Boolean,
) = ArcadeGame("Title", "name", "", "", width, height, vertical)

class ArcadeViewTest {
    @Test
    fun `a horizontal game keeps its size and the arcade pad`() {
        val view = arcadeView(game(384, 224, false))

        assertEquals(GameSize(384, 224), view.gameSize)
        assertEquals("arcade", view.padId)
        assertFalse(view.keepClear)
    }

    @Test
    fun `a vertical game keeps its upright size and gets the vertical pad kept clear`() {
        val view = arcadeView(game(224, 256, true))

        assertEquals(GameSize(224, 256), view.gameSize)
        assertEquals("arcade_vertical", view.padId)
        assertTrue(view.keepClear)
    }

    @Test
    fun `a game absent from the list gets the platform size and the arcade pad`() {
        val view = arcadeView(null)

        assertEquals(GameSize(320, 224), view.gameSize)
        assertEquals("arcade", view.padId)
        assertFalse(view.keepClear)
    }
}
