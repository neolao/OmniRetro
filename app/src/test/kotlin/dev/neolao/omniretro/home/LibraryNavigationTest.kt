package dev.neolao.omniretro.home

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryNavigationTest {
    @Test
    fun `navFormFor gives a bottom bar just under 600 dp`() {
        assertEquals(NavForm.BOTTOM_BAR, navFormFor(599))
    }

    @Test
    fun `navFormFor gives a rail from 600 dp`() {
        assertEquals(NavForm.RAIL, navFormFor(600))
        assertEquals(NavForm.RAIL, navFormFor(1280))
    }

    @Test
    fun `navFormFor gives a bottom bar for zero or negative widths`() {
        assertEquals(NavForm.BOTTOM_BAR, navFormFor(0))
        assertEquals(NavForm.BOTTOM_BAR, navFormFor(-5))
    }

    @Test
    fun `tabAfter moves to the next and previous tab`() {
        assertEquals(LibraryTab.Systems, tabAfter(LibraryTab.Home, 1))
        assertEquals(LibraryTab.Systems, tabAfter(LibraryTab.Search, -1))
    }

    @Test
    fun `tabAfter wraps from Settings to Home and back`() {
        assertEquals(LibraryTab.Home, tabAfter(LibraryTab.Settings, 1))
        assertEquals(LibraryTab.Settings, tabAfter(LibraryTab.Home, -1))
    }

    @Test
    fun `tabStepFor maps L1 to previous and R1 to next`() {
        assertEquals(-1, tabStepFor(KeyEvent.KEYCODE_BUTTON_L1))
        assertEquals(1, tabStepFor(KeyEvent.KEYCODE_BUTTON_R1))
    }

    @Test
    fun `tabStepFor ignores other keys`() {
        assertEquals(0, tabStepFor(KeyEvent.KEYCODE_BUTTON_A))
        assertEquals(0, tabStepFor(KeyEvent.KEYCODE_BUTTON_L2))
    }

    @Test
    fun `opensGameMenu accepts Y and MENU`() {
        assertTrue(opensGameMenu(KeyEvent.KEYCODE_BUTTON_Y))
        assertTrue(opensGameMenu(KeyEvent.KEYCODE_MENU))
    }

    @Test
    fun `opensGameMenu rejects A, B, X and unrelated keys`() {
        assertFalse(opensGameMenu(KeyEvent.KEYCODE_BUTTON_A))
        assertFalse(opensGameMenu(KeyEvent.KEYCODE_BUTTON_B))
        assertFalse(opensGameMenu(KeyEvent.KEYCODE_BUTTON_X))
        assertFalse(opensGameMenu(KeyEvent.KEYCODE_DPAD_CENTER))
    }

    @Test
    fun `cardWidthFor grows with the window at 600 and 840 dp`() {
        assertEquals(150, cardWidthFor(599, 890))
        assertEquals(170, cardWidthFor(600, 890))
        assertEquals(170, cardWidthFor(839, 890))
        assertEquals(190, cardWidthFor(840, 890))
    }

    @Test
    fun `cardWidthFor keeps the phone width on a tall phone and the wide width on a tablet`() {
        assertEquals(150, cardWidthFor(411, 890))
        assertEquals(190, cardWidthFor(900, 1200))
    }

    @Test
    fun `cardWidthFor shrinks a card to fit a landscape phone height`() {
        // 60 % of 363 is 217 dp; minus 64 dp of titles leaves 153 dp of cover, 114 dp wide at 3:4.
        assertEquals(114, cardWidthFor(866, 363))
    }

    @Test
    fun `cardWidthFor never goes below 96 dp`() {
        assertEquals(96, cardWidthFor(866, 100))
        assertEquals(96, cardWidthFor(0, 0))
    }

    private val ok = KeyEvent.KEYCODE_DPAD_CENTER

    @Test
    fun `OkHold swallows the press and lets the release through for a short press`() {
        val hold = OkHold()
        assertEquals(OkKeyAction.Consume, hold.onKey(ok, isDown = true, repeatCount = 0))
        assertEquals(OkKeyAction.Pass, hold.onKey(ok, isDown = false, repeatCount = 0))
    }

    @Test
    fun `OkHold opens the menu at the first repeat and swallows later repeats`() {
        val hold = OkHold()
        hold.onKey(ok, isDown = true, repeatCount = 0)
        assertEquals(OkKeyAction.ConsumeAndOpenMenu, hold.onKey(ok, isDown = true, repeatCount = 1))
        assertEquals(OkKeyAction.Consume, hold.onKey(ok, isDown = true, repeatCount = 2))
    }

    @Test
    fun `OkHold swallows the release after a hold`() {
        val hold = OkHold()
        hold.onKey(ok, isDown = true, repeatCount = 0)
        hold.onKey(ok, isDown = true, repeatCount = 1)
        assertEquals(OkKeyAction.Consume, hold.onKey(ok, isDown = false, repeatCount = 0))
    }

    @Test
    fun `OkHold treats the press after a hold as a short press`() {
        val hold = OkHold()
        hold.onKey(ok, isDown = true, repeatCount = 0)
        hold.onKey(ok, isDown = true, repeatCount = 1)
        hold.onKey(ok, isDown = false, repeatCount = 0)
        assertEquals(OkKeyAction.Consume, hold.onKey(ok, isDown = true, repeatCount = 0))
        assertEquals(OkKeyAction.Pass, hold.onKey(ok, isDown = false, repeatCount = 0))
    }

    @Test
    fun `OkHold passes a release without a press`() {
        assertEquals(OkKeyAction.Pass, OkHold().onKey(ok, isDown = false, repeatCount = 0))
    }

    @Test
    fun `OkHold passes repeats of a press it did not see start`() {
        assertEquals(OkKeyAction.Pass, OkHold().onKey(ok, isDown = true, repeatCount = 3))
    }

    @Test
    fun `OkHold treats Enter and numpad Enter like the centre key`() {
        for (key in listOf(KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER)) {
            val hold = OkHold()
            hold.onKey(key, isDown = true, repeatCount = 0)
            assertEquals(OkKeyAction.ConsumeAndOpenMenu, hold.onKey(key, isDown = true, repeatCount = 1))
        }
    }

    @Test
    fun `OkHold ignores other keys and keeps a hold going`() {
        val hold = OkHold()
        hold.onKey(ok, isDown = true, repeatCount = 0)
        hold.onKey(ok, isDown = true, repeatCount = 1)
        assertEquals(OkKeyAction.Pass, hold.onKey(KeyEvent.KEYCODE_DPAD_DOWN, isDown = true, repeatCount = 1))
        assertEquals(OkKeyAction.Pass, hold.onKey(KeyEvent.KEYCODE_BUTTON_Y, isDown = false, repeatCount = 0))
        assertEquals(OkKeyAction.Consume, hold.onKey(ok, isDown = false, repeatCount = 0))
    }

    @Test
    fun `OkReleaseGuard swallows the repeats and the release of the hold that opened the menu`() {
        val guard = OkReleaseGuard()
        assertTrue(guard.swallows(ok, isDown = true, repeatCount = 4))
        assertTrue(guard.swallows(ok, isDown = false, repeatCount = 0))
    }

    @Test
    fun `OkReleaseGuard lets a fresh press through and stops swallowing`() {
        val guard = OkReleaseGuard()
        guard.swallows(ok, isDown = false, repeatCount = 0)
        assertFalse(guard.swallows(ok, isDown = true, repeatCount = 0))
        assertFalse(guard.swallows(ok, isDown = false, repeatCount = 0))
    }

    @Test
    fun `OkReleaseGuard never swallows other keys`() {
        val guard = OkReleaseGuard()
        assertFalse(guard.swallows(KeyEvent.KEYCODE_DPAD_DOWN, isDown = true, repeatCount = 0))
        assertTrue(guard.swallows(ok, isDown = false, repeatCount = 0))
    }
}
