package dev.neolao.omniretro.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PauseMenuTest {
    @Test
    fun `groups hold resume alone, then states, then settings, then restart and quit`() {
        val expected =
            listOf(
                listOf(PauseEntry.Resume),
                listOf(
                    PauseEntry.FastForward,
                    PauseEntry.QuickSave,
                    PauseEntry.QuickLoad,
                    PauseEntry.SaveSlot,
                    PauseEntry.LoadSlot,
                ),
                listOf(PauseEntry.Display, PauseEntry.GameOptions, PauseEntry.TouchControls, PauseEntry.TouchProfile),
                listOf(PauseEntry.Restart, PauseEntry.Quit),
            )
        assertEquals(expected, pauseGroups(hasProfiles = true, oneScreen = false))
    }

    @Test
    fun `groups leave out the touch profile when there are no profiles and keep the other entries`() {
        val settings = pauseGroups(hasProfiles = false, oneScreen = false)[2]
        assertEquals(listOf(PauseEntry.Display, PauseEntry.GameOptions, PauseEntry.TouchControls), settings)
        assertEquals(4, pauseGroups(hasProfiles = false, oneScreen = false).size)
        assertEquals(
            listOf(PauseEntry.Restart, PauseEntry.Quit),
            pauseGroups(hasProfiles = false, oneScreen = false).last(),
        )
    }

    @Test
    fun `groups offer the screen switch first among the settings only on one screen`() {
        val withSwitch = pauseGroups(hasProfiles = false, oneScreen = true)

        assertEquals(
            listOf(PauseEntry.SwitchScreen, PauseEntry.Display, PauseEntry.GameOptions, PauseEntry.TouchControls),
            withSwitch[2],
        )
        assertEquals(4, withSwitch.size)
        assertFalse(pauseGroups(hasProfiles = true, oneScreen = false).flatten().contains(PauseEntry.SwitchScreen))
    }

    @Test
    fun `columns is one on a portrait phone`() {
        assertEquals(1, pauseColumns(411f, 890f, groupCount = 4))
    }

    @Test
    fun `columns is the group count on a landscape phone`() {
        assertEquals(4, pauseColumns(866f, 363f, groupCount = 4))
    }

    @Test
    fun `columns is the group count on a tablet taller than wide when it is 600 dp wide`() {
        assertEquals(4, pauseColumns(600f, 900f, groupCount = 4))
        assertEquals(1, pauseColumns(599f, 900f, groupCount = 4))
    }

    @Test
    fun `columns is one on a degenerate window`() {
        assertEquals(1, pauseColumns(0f, 0f, groupCount = 4))
        assertEquals(1, pauseColumns(500f, 0f, groupCount = 4))
    }
}
