package dev.neolao.omniretro.game

import dev.neolao.omniretro.state.StateKind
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

    @Test
    fun `every entry is ready while no work runs`() {
        for (entry in PauseEntry.entries) {
            assertEquals(EntryAvailability.Ready, availability(entry, null))
        }
    }

    @Test
    fun `the entry whose work runs is busy and the entries needing the idle core are refused`() {
        val work = PauseWork(PauseEntry.QuickSave)
        assertEquals(EntryAvailability.Busy, availability(PauseEntry.QuickSave, work))
        val refused =
            listOf(
                PauseEntry.Resume,
                PauseEntry.FastForward,
                PauseEntry.QuickLoad,
                PauseEntry.SaveSlot,
                PauseEntry.LoadSlot,
                PauseEntry.ChangeDisc,
                PauseEntry.RecalibrateTilt,
                PauseEntry.Restart,
                PauseEntry.Quit,
            )
        for (entry in refused) {
            assertEquals(entry.name, EntryAvailability.Refused, availability(entry, work))
        }
    }

    @Test
    fun `the settings entries stay ready while work runs`() {
        val work = PauseWork(PauseEntry.Restart)
        val ready =
            listOf(
                PauseEntry.SwitchScreen,
                PauseEntry.Display,
                PauseEntry.GameOptions,
                PauseEntry.TouchControls,
                PauseEntry.TouchProfile,
            )
        for (entry in ready) {
            assertEquals(entry.name, EntryAvailability.Ready, availability(entry, work))
        }
    }

    @Test
    fun `display and game options stay ready while their own change applies, the others are refused`() {
        for (own in listOf(PauseEntry.Display, PauseEntry.GameOptions)) {
            val work = PauseWork(own)
            assertEquals(EntryAvailability.Ready, availability(own, work))
            assertEquals(EntryAvailability.Refused, availability(PauseEntry.Resume, work))
            assertEquals(EntryAvailability.Refused, availability(PauseEntry.Quit, work))
        }
    }

    @Test
    fun `a slot is busy only for the mode and number being worked`() {
        val work = PauseWork(PauseEntry.SaveSlot, slot = 2)
        assertEquals(EntryAvailability.Busy, slotAvailability(SlotMode.Save, 2, work))
        assertEquals(EntryAvailability.Refused, slotAvailability(SlotMode.Save, 3, work))
        assertEquals(EntryAvailability.Refused, slotAvailability(SlotMode.Load, 2, work))
    }

    @Test
    fun `a slot is ready while no work runs and refused during other work`() {
        assertEquals(EntryAvailability.Ready, slotAvailability(SlotMode.Load, 1, null))
        assertEquals(EntryAvailability.Refused, slotAvailability(SlotMode.Load, 1, PauseWork(PauseEntry.QuickLoad)))
    }

    @Test
    fun `saving and loading a state give the work of their own entry, with the slot number`() {
        assertEquals(PauseWork(PauseEntry.QuickSave), saveWork(StateKind.Quick))
        assertEquals(PauseWork(PauseEntry.SaveSlot, slot = 3), saveWork(StateKind.Slot(3)))
        assertEquals(PauseWork(PauseEntry.QuickLoad), loadWork(StateKind.Quick))
        assertEquals(PauseWork(PauseEntry.LoadSlot, slot = 1), loadWork(StateKind.Slot(1)))
    }
}
