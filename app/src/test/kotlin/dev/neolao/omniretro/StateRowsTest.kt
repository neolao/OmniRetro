package dev.neolao.omniretro

import dev.neolao.omniretro.home.StateContent
import dev.neolao.omniretro.home.StateEntry
import dev.neolao.omniretro.home.mentionsInGameSave
import dev.neolao.omniretro.state.ListedState
import dev.neolao.omniretro.state.StateFile
import dev.neolao.omniretro.state.StateKind
import dev.neolao.omniretro.state.StateRead
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.util.Locale
import java.util.TimeZone

class StateRowsTest {
    private val kinds =
        listOf(
            StateKind.Slot(1),
            StateKind.Slot(2),
            StateKind.Slot(3),
            StateKind.Slot(4),
            StateKind.Quick,
            StateKind.Auto,
        )

    private fun file(takenAt: Long) = StateFile("mgba", takenAt, null, null, byteArrayOf(7, 8), byteArrayOf(1))

    @Test
    fun `rows keep the six states in order`() {
        val rows = stateRows(kinds.map { ListedState(it, StateRead.Missing) }) { "" }
        assertEquals(
            listOf(
                StateEntry.Slot1,
                StateEntry.Slot2,
                StateEntry.Slot3,
                StateEntry.Slot4,
                StateEntry.Quick,
                StateEntry.Auto,
            ),
            rows.map { it.entry },
        )
    }

    @Test
    fun `a missing state is empty and an undecodable one is unreadable`() {
        val rows =
            stateRows(
                listOf(
                    ListedState(StateKind.Slot(1), StateRead.Missing),
                    ListedState(StateKind.Slot(2), StateRead.Unreadable(IOException("bad"))),
                ),
            ) { "" }
        assertEquals(StateContent.Empty, rows[0].content)
        assertEquals(StateContent.Unreadable, rows[1].content)
    }

    @Test
    fun `a loaded state carries its screenshot and formatted date`() {
        val rows = stateRows(listOf(ListedState(StateKind.Quick, StateRead.Loaded(file(5000))))) { "at $it" }
        val content = rows[0].content as StateContent.Filled
        assertArrayEquals(byteArrayOf(7, 8), content.png)
        assertEquals("at 5000", content.date)
    }

    @Test
    fun `entries map back to their state kind`() {
        assertEquals(StateKind.Slot(3), StateEntry.Slot3.kind())
        assertEquals(StateKind.Quick, StateEntry.Quick.kind())
        assertEquals(StateKind.Auto, StateEntry.Auto.kind())
    }

    @Test
    fun `date is formatted in the given locale and zone`() {
        val text = formatTakenAt(86_400_000L * 365, Locale.US, TimeZone.getTimeZone("UTC"))
        assertEquals("Jan 1, 1971, 12:00 AM", text.replace(' ', ' '))
    }

    @Test
    fun `only the autosave confirmation mentions the in-game save`() {
        assertTrue(StateEntry.Auto.mentionsInGameSave())
        assertFalse(StateEntry.Quick.mentionsInGameSave())
        assertFalse(StateEntry.Slot2.mentionsInGameSave())
    }
}
