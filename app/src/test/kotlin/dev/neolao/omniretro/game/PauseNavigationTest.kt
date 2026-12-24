package dev.neolao.omniretro.game

import dev.neolao.omniretro.state.StateListing
import dev.neolao.omniretro.state.StateSummary
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class PauseNavigationTest {
    @Test
    fun `back in the menu resumes the game`() {
        assertEquals(PauseBack.Resume, PauseScreen.Menu.back())
    }

    @Test
    fun `back in a grid returns to the menu`() {
        assertEquals(PauseBack.Show(PauseScreen.Menu), PauseScreen.Grid(SlotMode.Save).back())
        assertEquals(PauseBack.Show(PauseScreen.Menu), PauseScreen.Grid(SlotMode.Load).back())
    }

    @Test
    fun `back in a confirmation returns to its grid`() {
        val confirm = PauseScreen.Confirm(SlotMode.Load, 2)
        assertEquals(PauseBack.Show(PauseScreen.Grid(SlotMode.Load)), confirm.back())
    }

    @Test
    fun `back in the display screen or the restart confirmation returns to the menu`() {
        assertEquals(PauseBack.Show(PauseScreen.Menu), PauseScreen.Display.back())
        assertEquals(PauseBack.Show(PauseScreen.Menu), PauseScreen.ConfirmRestart.back())
        assertEquals(PauseBack.Show(PauseScreen.Menu), PauseScreen.Profiles.back())
    }

    @Test
    fun `back in the game options returns to the menu and back in its reset confirmation returns to the options`() {
        assertEquals(PauseBack.Show(PauseScreen.Menu), PauseScreen.GameOptions.back())
        assertEquals(PauseBack.Show(PauseScreen.GameOptions), PauseScreen.ConfirmResetOptions.back())
    }

    @Test
    fun `only an occupied slot asks to be overwritten and every readable slot asks to be loaded`() {
        assertEquals(true, SlotMode.Save.asksConfirmation(occupied = true))
        assertEquals(false, SlotMode.Save.asksConfirmation(occupied = false))
        assertEquals(true, SlotMode.Load.asksConfirmation(occupied = true))
        assertEquals(true, SlotMode.Load.asksConfirmation(occupied = false))
    }

    @Test
    fun `loading needs a readable state while saving fits any slot`() {
        val loaded = StateListing.Present(StateSummary("mgba", 1, byteArrayOf()))
        val unreadable = StateListing.Unreadable(IOException("bad"))
        assertEquals(true, SlotMode.Load.actionable(loaded))
        assertEquals(false, SlotMode.Load.actionable(unreadable))
        assertEquals(false, SlotMode.Load.actionable(StateListing.OtherCore("Gambatte")))
        assertEquals(true, SlotMode.Save.actionable(StateListing.OtherCore("Gambatte")))
        assertEquals(false, SlotMode.Load.actionable(StateListing.Missing))
        assertEquals(false, SlotMode.Load.actionable(null))
        assertEquals(true, SlotMode.Save.actionable(StateListing.Missing))
        assertEquals(true, SlotMode.Save.actionable(unreadable))
    }

    @Test
    fun `a slot holding a state is occupied even when it cannot be read`() {
        val loaded = StateListing.Present(StateSummary("mgba", 1, byteArrayOf()))
        assertEquals(true, isOccupied(loaded))
        assertEquals(true, isOccupied(StateListing.Unreadable(IOException("bad"))))
        assertEquals(true, isOccupied(StateListing.OtherCore("mGBA")))
        assertEquals(false, isOccupied(StateListing.Missing))
        assertEquals(false, isOccupied(null))
    }

    @Test
    fun `back in the touch editor returns to the menu when nothing changed`() {
        assertEquals(PauseBack.Show(PauseScreen.Menu), PauseScreen.TouchEdit.back(touchEditDirty = false))
    }

    @Test
    fun `back in the touch editor asks to discard when something changed`() {
        assertEquals(PauseBack.Show(PauseScreen.ConfirmDiscard), PauseScreen.TouchEdit.back(touchEditDirty = true))
    }

    @Test
    fun `back in the discard confirmation keeps editing`() {
        assertEquals(PauseBack.Show(PauseScreen.TouchEdit), PauseScreen.ConfirmDiscard.back())
    }
}
