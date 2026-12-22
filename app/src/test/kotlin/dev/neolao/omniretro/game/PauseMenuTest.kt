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
        assertEquals(
            expected,
            pauseGroups(
                hasProfiles = true,
                oneScreen = false,
                discCount = 0,
                canRecalibrateTilt = false,
                touchControls = true,
            ),
        )
    }

    @Test
    fun `groups leave out the touch profile when there are no profiles and keep the other entries`() {
        val settings =
            pauseGroups(
                hasProfiles = false,
                oneScreen = false,
                discCount = 0,
                canRecalibrateTilt = false,
                touchControls = true,
            )[2]
        assertEquals(listOf(PauseEntry.Display, PauseEntry.GameOptions, PauseEntry.TouchControls), settings)
        assertEquals(
            4,
            pauseGroups(
                hasProfiles = false,
                oneScreen = false,
                discCount = 0,
                canRecalibrateTilt = false,
                touchControls = true,
            ).size,
        )
        assertEquals(
            listOf(PauseEntry.Restart, PauseEntry.Quit),
            pauseGroups(
                hasProfiles = false,
                oneScreen = false,
                discCount = 0,
                canRecalibrateTilt = false,
                touchControls = true,
            ).last(),
        )
    }

    @Test
    fun `groups offer the screen switch first among the settings only on one screen`() {
        val withSwitch =
            pauseGroups(
                hasProfiles = false,
                oneScreen = true,
                discCount = 0,
                canRecalibrateTilt = false,
                touchControls = true,
            )

        assertEquals(
            listOf(PauseEntry.SwitchScreen, PauseEntry.Display, PauseEntry.GameOptions, PauseEntry.TouchControls),
            withSwitch[2],
        )
        assertEquals(4, withSwitch.size)
        val entries =
            pauseGroups(
                hasProfiles = true,
                oneScreen = false,
                discCount = 0,
                canRecalibrateTilt = false,
                touchControls = true,
            ).flatten()
        assertFalse(entries.contains(PauseEntry.SwitchScreen))
    }

    @Test
    fun `groups offer the disc change after the screen switch only with two discs or more`() {
        val two =
            pauseGroups(
                hasProfiles = false,
                oneScreen = true,
                discCount = 2,
                canRecalibrateTilt = false,
                touchControls = true,
            )
        val three =
            pauseGroups(
                hasProfiles = false,
                oneScreen = false,
                discCount = 3,
                canRecalibrateTilt = false,
                touchControls = true,
            )

        assertEquals(
            listOf(
                PauseEntry.SwitchScreen,
                PauseEntry.ChangeDisc,
                PauseEntry.Display,
                PauseEntry.GameOptions,
                PauseEntry.TouchControls,
            ),
            two[2],
        )
        assertEquals(PauseEntry.ChangeDisc, three[2].first())
        assertEquals(4, three.size)
    }

    @Test
    fun `groups leave out the disc change with one disc and with none`() {
        for (count in listOf(0, 1)) {
            val entries =
                pauseGroups(
                    hasProfiles = true,
                    oneScreen = false,
                    discCount = count,
                    canRecalibrateTilt = false,
                    touchControls = true,
                ).flatten()
            assertFalse(entries.contains(PauseEntry.ChangeDisc))
        }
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

    @Test
    fun `groups end the settings with the tilt recalibration only when asked`() {
        val with =
            pauseGroups(
                hasProfiles = true,
                oneScreen = false,
                discCount = 0,
                canRecalibrateTilt = true,
                touchControls = true,
            )
        val without =
            pauseGroups(
                hasProfiles = true,
                oneScreen = false,
                discCount = 0,
                canRecalibrateTilt = false,
                touchControls = true,
            )

        assertEquals(PauseEntry.RecalibrateTilt, with[2].last())
        assertEquals(without[2] + PauseEntry.RecalibrateTilt, with[2])
        assertFalse(without.flatten().contains(PauseEntry.RecalibrateTilt))
    }

    @Test
    fun `groups leave out every touch entry without touch controls`() {
        val entries =
            pauseGroups(
                hasProfiles = true,
                oneScreen = false,
                discCount = 0,
                canRecalibrateTilt = true,
                touchControls = false,
            )
        assertEquals(listOf(PauseEntry.Display, PauseEntry.GameOptions), entries[2])
    }

    @Test
    fun `groups keep the other settings and the four groups without touch controls`() {
        val groups =
            pauseGroups(
                hasProfiles = false,
                oneScreen = true,
                discCount = 2,
                canRecalibrateTilt = false,
                touchControls = false,
            )
        assertEquals(
            listOf(PauseEntry.SwitchScreen, PauseEntry.ChangeDisc, PauseEntry.Display, PauseEntry.GameOptions),
            groups[2],
        )
        assertEquals(4, groups.size)
    }
}
