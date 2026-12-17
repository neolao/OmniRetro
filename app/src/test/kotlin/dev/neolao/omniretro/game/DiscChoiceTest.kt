package dev.neolao.omniretro.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DiscChoiceTest {
    @Test
    fun `names the discs in order from the launch disc names, without extension`() {
        val names = listOf("Game (Disc 1).chd", "Game (Disc 2).chd")

        assertEquals(
            listOf(DiscChoice(1, "Game (Disc 1)"), DiscChoice(2, "Game (Disc 2)")),
            discChoices(2, names),
        )
    }

    @Test
    fun `names a cue disc by its sheet whatever its tracks are`() {
        val names = listOf("A.cue", "B.cue")

        assertEquals(listOf(DiscChoice(1, "A"), DiscChoice(2, "B")), discChoices(2, names))
    }

    @Test
    fun `keeps a dot of the disc name`() {
        val names = listOf("Dr. Mario.cue", "B.cue")

        assertEquals(listOf(DiscChoice(1, "Dr. Mario"), DiscChoice(2, "B")), discChoices(2, names))
    }

    @Test
    fun `gives numbers only when the names do not match the disc count`() {
        val names = listOf("One.pbp")

        assertEquals(listOf(DiscChoice(1, null), DiscChoice(2, null), DiscChoice(3, null)), discChoices(3, names))
    }

    @Test
    fun `gives numbers only when no name is known`() {
        assertEquals(listOf(DiscChoice(1, null), DiscChoice(2, null)), discChoices(2, emptyList()))
    }

    @Test
    fun `inserts the stored disc when the core has several and another one is in the drive`() {
        assertEquals(1, discToInsert(stored = 1, count = 2, current = 0))
        assertEquals(0, discToInsert(stored = 0, count = 3, current = 2))
    }

    @Test
    fun `inserts nothing when the stored disc is already in the drive`() {
        assertNull(discToInsert(stored = 1, count = 2, current = 1))
    }

    @Test
    fun `inserts nothing for a state without a disc or a game of fewer than two discs`() {
        assertNull(discToInsert(stored = null, count = 2, current = 1))
        assertNull(discToInsert(stored = 1, count = 1, current = 0))
        assertNull(discToInsert(stored = 1, count = 0, current = 0))
    }

    @Test
    fun `inserts nothing for a stored disc the core does not have`() {
        assertNull(discToInsert(stored = 2, count = 2, current = 0))
    }

    @Test
    fun `puts the previous disc back when the core refuses a state after a swap`() {
        assertEquals(0, discToPutBack(previous = 0, inserted = 1, outcome = RestoreOutcome.Refused))
        assertEquals(2, discToPutBack(previous = 2, inserted = 0, outcome = RestoreOutcome.Refused))
    }

    @Test
    fun `puts nothing back when the core refuses a state without a swap`() {
        assertNull(discToPutBack(previous = 1, inserted = null, outcome = RestoreOutcome.Refused))
    }

    @Test
    fun `puts nothing back when the core does not answer`() {
        assertNull(discToPutBack(previous = 0, inserted = 1, outcome = RestoreOutcome.NoAnswer))
    }

    @Test
    fun `puts nothing back when the restore succeeds`() {
        assertNull(discToPutBack(previous = 0, inserted = 1, outcome = RestoreOutcome.Restored))
    }
}
