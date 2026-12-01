package dev.neolao.omniretro.state

import dev.neolao.omniretro.folder.Crash
import dev.neolao.omniretro.folder.FaultyFolder
import dev.neolao.omniretro.folder.FileFolder
import dev.neolao.omniretro.save.SaveRead
import dev.neolao.omniretro.save.SaveWrite
import dev.neolao.omniretro.save.backupName
import dev.neolao.omniretro.save.completeName
import dev.neolao.omniretro.save.tempName
import dev.neolao.omniretro.save.writeSave
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

/** Over an old state, a write makes six changes (see SaveStoreTest). */
private const val LAST_CHANGE = 6

class StateStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun stateOf(marker: Int) =
        StateFile(
            "mgba",
            marker.toLong(),
            null,
            null,
            byteArrayOf(1),
            byteArrayOf(marker.toByte()),
        )

    private fun marker(read: StateRead): Long = (read as StateRead.Loaded).file.takenAt

    @Test
    fun `names the files after the game and the kind`() {
        assertEquals("Game.slot3.omstate", stateFileName("Game", StateKind.Slot(3)))
        assertEquals("Game.quick.omstate", stateFileName("Game", StateKind.Quick))
        assertEquals("Game.auto.omstate", stateFileName("Game", StateKind.Auto))
    }

    @Test
    fun `has four numbered slots`() {
        assertEquals(4, STATE_SLOT_COUNT)
    }

    @Test
    fun `reads back what was written`() {
        val dir = FileFolder(tmp.root)
        assertEquals(SaveWrite.Written, writeState(dir, "Game", StateKind.Quick, stateOf(7)))
        assertEquals(7L, marker(readState(dir, "Game", StateKind.Quick)))
    }

    @Test
    fun `a missing state is missing`() {
        assertEquals(StateRead.Missing, readState(FileFolder(tmp.root), "Game", StateKind.Auto))
    }

    @Test
    fun `a corrupt state file is unreadable, not missing`() {
        File(tmp.root, "Game.auto.omstate").writeBytes(byteArrayOf(1, 2, 3))
        assertTrue(readState(FileFolder(tmp.root), "Game", StateKind.Auto) is StateRead.Unreadable)
    }

    @Test
    fun `an unreadable folder listing is unreadable, not missing`() {
        val dir = FaultyFolder(FileFolder(tmp.root), listingFails = true)
        assertTrue(readState(dir, "Game", StateKind.Auto) is StateRead.Unreadable)
    }

    @Test
    fun `writing replaces only that state`() {
        val dir = FileFolder(tmp.root)
        writeSave(dir, "Game.srm", byteArrayOf(4))
        writeState(dir, "Game", StateKind.Slot(1), stateOf(1))
        writeState(dir, "Game", StateKind.Slot(2), stateOf(2))
        writeState(dir, "Game", StateKind.Slot(1), stateOf(3))
        assertEquals(3L, marker(readState(dir, "Game", StateKind.Slot(1))))
        assertEquals(2L, marker(readState(dir, "Game", StateKind.Slot(2))))
        assertArrayEquals(byteArrayOf(4), File(tmp.root, "Game.srm").readBytes())
        assertEquals(setOf("Game.srm", "Game.slot1.omstate", "Game.slot2.omstate"), tmp.root.list()!!.toSet())
    }

    @Test
    fun `a failure at any step of a write leaves the old or the new state and the neighbours`() {
        for (crash in listOf(false, true)) {
            for (failAt in 1..LAST_CHANGE) {
                val root = tmp.newFolder()
                val dir = FileFolder(root)
                writeSave(dir, "Game.srm", byteArrayOf(4))
                writeState(dir, "Game", StateKind.Slot(2), stateOf(2))
                writeState(dir, "Game", StateKind.Slot(1), stateOf(1))
                try {
                    writeState(FaultyFolder(dir, failAt, crash), "Game", StateKind.Slot(1), stateOf(9))
                } catch (e: Crash) {
                    // The process died: the next read settles what is left.
                }
                val seen = marker(readState(dir, "Game", StateKind.Slot(1)))
                assertTrue("failAt $failAt crash $crash: $seen", seen == 1L || seen == 9L)
                assertEquals(2L, marker(readState(dir, "Game", StateKind.Slot(2))))
                assertArrayEquals(byteArrayOf(4), File(root, "Game.srm").readBytes())
            }
        }
    }

    @Test
    fun `lists the four slots by exact name`() {
        val dir = FileFolder(tmp.root)
        writeState(dir, "Game", StateKind.Slot(2), stateOf(2))
        File(tmp.root, "Game.slot3.omstate").writeBytes(byteArrayOf(0))
        File(
            tmp.root,
            "Game.slot1.sync-conflict-20261130-120000-ABCDEFG.omstate",
        ).writeBytes(encodeStateFile(stateOf(5)))
        File(tmp.root, ".syncthing.omniretro-12345678.new").writeBytes(encodeStateFile(stateOf(6)))
        writeState(dir, "Game.slot1", StateKind.Quick, stateOf(8))

        val slots = listSlots(dir, "Game")

        assertEquals(STATE_SLOT_COUNT, slots.size)
        assertEquals(StateRead.Missing, slots[0])
        assertEquals(2L, marker(slots[1]))
        assertTrue(slots[2] is StateRead.Unreadable)
        assertEquals(StateRead.Missing, slots[3])
    }

    @Test
    fun `a game literally named Game dot slot1 keeps its own files apart`() {
        val dir = FileFolder(tmp.root)
        writeState(dir, "Game", StateKind.Slot(1), stateOf(1))
        writeState(dir, "Game.slot1", StateKind.Slot(1), stateOf(2))
        assertEquals(1L, marker(readState(dir, "Game", StateKind.Slot(1))))
        assertEquals(2L, marker(readState(dir, "Game.slot1", StateKind.Slot(1))))
    }

    @Test
    fun `leaves scratch files out of the slots after a failed write`() {
        val dir = FileFolder(tmp.root)
        writeState(dir, "Game", StateKind.Slot(1), stateOf(1))
        val name = "Game.slot1.omstate"
        File(tmp.root, completeName(name)).writeBytes(encodeStateFile(stateOf(9)))
        File(tmp.root, tempName(name)).writeBytes(byteArrayOf(1))
        File(tmp.root, backupName(name)).writeBytes(byteArrayOf(1))
        assertEquals(1L, marker(listSlots(dir, "Game")[0]))
    }

    // Resume decision

    private val saved = byteArrayOf(10, 20, 30)
    private val other = byteArrayOf(40)

    private fun autosave(
        atStart: ByteArray? = null,
        atWrite: ByteArray? = null,
    ): StateRead.Loaded =
        StateRead.Loaded(
            StateFile(
                "mgba",
                1L,
                atStart?.let { saveRamHash(it) },
                atWrite?.let { saveRamHash(it) },
                ByteArray(0),
                byteArrayOf(1),
            ),
        )

    @Test
    fun `starts from the save when the switch is off`() {
        val decision = decideResume(false, autosave(atWrite = saved), SaveRead.Loaded(saved))
        assertEquals(ResumeDecision.StartFromSave, decision)
    }

    @Test
    fun `starts from the save when there is no autosave`() {
        assertEquals(ResumeDecision.StartFromSave, decideResume(true, StateRead.Missing, SaveRead.Loaded(saved)))
    }

    @Test
    fun `reports an unreadable autosave`() {
        val unreadable = StateRead.Unreadable(IOException("bad"))
        assertEquals(ResumeDecision.AutosaveUnreadable, decideResume(true, unreadable, SaveRead.Loaded(saved)))
    }

    @Test
    fun `resumes when the save RAM is missing`() {
        val autosave = autosave(atWrite = saved)
        assertEquals(ResumeDecision.Resume(autosave.file), decideResume(true, autosave, SaveRead.Missing))
    }

    @Test
    fun `resumes when the save RAM is the one written with the autosave`() {
        val autosave = autosave(atStart = other, atWrite = saved)
        assertEquals(ResumeDecision.Resume(autosave.file), decideResume(true, autosave, SaveRead.Loaded(saved)))
    }

    @Test
    fun `resumes when the save RAM is the one the session started with`() {
        val autosave = autosave(atStart = saved, atWrite = other)
        assertEquals(ResumeDecision.Resume(autosave.file), decideResume(true, autosave, SaveRead.Loaded(saved)))
    }

    @Test
    fun `lets the player choose when the save RAM differs`() {
        val autosave = autosave(atStart = other, atWrite = other)
        assertEquals(ResumeDecision.Choose(autosave.file), decideResume(true, autosave, SaveRead.Loaded(saved)))
    }

    @Test
    fun `lets the player choose when the autosave knows no save RAM and one exists`() {
        val autosave = autosave()
        assertEquals(ResumeDecision.Choose(autosave.file), decideResume(true, autosave, SaveRead.Loaded(saved)))
    }

    @Test
    fun `leaves an unreadable save RAM to the caller`() {
        val autosave = autosave(atWrite = saved)
        val decision = decideResume(true, autosave, SaveRead.Unreadable(IOException("bad")))
        assertEquals(ResumeDecision.SaveUnreadable, decision)
    }
}
