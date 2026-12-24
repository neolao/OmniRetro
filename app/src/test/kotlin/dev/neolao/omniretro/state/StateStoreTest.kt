package dev.neolao.omniretro.state

import dev.neolao.omniretro.folder.Crash
import dev.neolao.omniretro.folder.FaultyFolder
import dev.neolao.omniretro.folder.FileFolder
import dev.neolao.omniretro.save.SaveRead
import dev.neolao.omniretro.save.SaveWrite
import dev.neolao.omniretro.save.StateDeletion
import dev.neolao.omniretro.save.completeName
import dev.neolao.omniretro.save.previousName
import dev.neolao.omniretro.save.tempName
import dev.neolao.omniretro.save.writeSave
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    private fun stateOf(
        marker: Int,
        coreId: String = "mgba",
    ) = StateFile(
        coreId,
        marker.toLong(),
        null,
        null,
        byteArrayOf(1),
        byteArrayOf(marker.toByte()),
    )

    private fun marker(read: StateRead): Long = (read as StateRead.Loaded).file.takenAt

    private fun takenAt(listing: StateListing): Long = (listing as StateListing.Present).summary.takenAt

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

        val slots = listSlots(dir, "Game", "mgba")

        assertEquals(STATE_SLOT_COUNT, slots.size)
        assertEquals(StateListing.Missing, slots[0])
        assertEquals(2L, takenAt(slots[1]))
        assertTrue(slots[2] is StateListing.Unreadable)
        assertEquals(StateListing.Missing, slots[3])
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
        File(tmp.root, previousName(name)).writeBytes(byteArrayOf(1))
        assertEquals(1L, takenAt(listSlots(dir, "Game", "mgba")[0]))
    }

    // Listing and deleting for the library

    private val allKinds =
        listOf(
            StateKind.Slot(1),
            StateKind.Slot(2),
            StateKind.Slot(3),
            StateKind.Slot(4),
            StateKind.Quick,
            StateKind.Auto,
        )

    @Test
    fun `lists the six states in a fixed order`() {
        val dir = FileFolder(tmp.root)
        writeState(dir, "Game", StateKind.Auto, stateOf(6))
        writeState(dir, "Game", StateKind.Slot(2), stateOf(2))

        val listed = listStates(dir, "Game", "mgba")

        assertEquals(allKinds, listed.map { it.kind })
        assertEquals(StateListing.Missing, listed[0].listing)
        assertEquals(2L, takenAt(listed[1].listing))
        assertEquals(StateListing.Missing, listed[4].listing)
        assertEquals(6L, takenAt(listed[5].listing))
    }

    @Test
    fun `lists slot quick and auto with their core, time and screenshot but no state`() {
        val dir = FileFolder(tmp.root)
        val kinds = listOf(StateKind.Slot(3), StateKind.Quick, StateKind.Auto)
        for ((index, kind) in kinds.withIndex()) {
            val file = StateFile("mgba", 100L + index, null, null, byteArrayOf(9, index.toByte()), byteArrayOf(5, 5, 5))
            writeState(dir, "Game", kind, file)
        }

        val listed = listStates(dir, "Game", "mgba")

        val summaries = listOf(listed[2], listed[4], listed[5]).map { (it.listing as StateListing.Present).summary }
        assertEquals(listOf(100L, 101L, 102L), summaries.map { it.takenAt })
        assertEquals(listOf("mgba", "mgba", "mgba"), summaries.map { it.coreId })
        assertEquals(
            listOf(listOf<Byte>(9, 0), listOf<Byte>(9, 1), listOf<Byte>(9, 2)),
            summaries.map { it.png.toList() },
        )
    }

    @Test
    fun `lists a state with a corrupt checksum as unreadable`() {
        val dir = FileFolder(tmp.root)
        writeState(dir, "Game", StateKind.Slot(1), stateOf(1))
        val file = File(tmp.root, "Game.slot1.omstate")
        val bytes = file.readBytes()
        bytes[bytes.size - 40] = (bytes[bytes.size - 40] + 1).toByte()
        file.writeBytes(bytes)

        assertTrue(listStates(dir, "Game", "mgba")[0].listing is StateListing.Unreadable)
    }

    @Test
    fun `loading a slot still restores the whole state`() {
        val dir = FileFolder(tmp.root)
        writeState(
            dir,
            "Game",
            StateKind.Slot(2),
            StateFile("mgba", 4L, null, null, byteArrayOf(1), byteArrayOf(7, 8, 9)),
        )

        val loaded = (readState(dir, "Game", StateKind.Slot(2)) as StateRead.Loaded).file

        assertArrayEquals(byteArrayOf(7, 8, 9), loaded.state)
        assertArrayEquals(byteArrayOf(1), loaded.png)
    }

    @Test
    fun `lists nothing but empty states in an empty folder`() {
        val listed = listStates(FileFolder(tmp.root), "Game", "mgba")
        assertEquals(6, listed.size)
        assertTrue(listed.all { it.listing == StateListing.Missing })
    }

    @Test
    fun `lists unreadable bytes as unreadable`() {
        File(tmp.root, "Game.quick.omstate").writeBytes(byteArrayOf(1, 2, 3))
        val listed = listStates(FileFolder(tmp.root), "Game", "mgba")
        assertTrue(listed[4].listing is StateListing.Unreadable)
        assertEquals(StateListing.Missing, listed[5].listing)
    }

    @Test
    fun `lists a state of a core with no name as unreadable`() {
        writeState(FileFolder(tmp.root), "Game", StateKind.Slot(1), stateOf(1, "snes9x"))
        val listed = listStates(FileFolder(tmp.root), "Game", "fceumm")
        val listing = listed[0].listing
        assertTrue(listing is StateListing.Unreadable)
        assertEquals("State of core snes9x, not fceumm", (listing as StateListing.Unreadable).cause.message)
    }

    @Test
    fun `lists a state of another built in core of the console as that core`() {
        writeState(FileFolder(tmp.root), "Game", StateKind.Slot(1), stateOf(1, "gambatte"))
        writeState(FileFolder(tmp.root), "Game", StateKind.Auto, stateOf(2, "mgba"))
        val underMgba = listStates(FileFolder(tmp.root), "Game", "mgba")
        val underGambatte = listStates(FileFolder(tmp.root), "Game", "gambatte")
        assertEquals(StateListing.OtherCore("Gambatte"), underMgba[0].listing)
        assertTrue(underMgba[5].listing is StateListing.Present)
        assertTrue(underGambatte[0].listing is StateListing.Present)
        assertEquals(StateListing.OtherCore("mGBA"), underGambatte[5].listing)
        assertEquals(StateListing.OtherCore("Gambatte"), listSlots(FileFolder(tmp.root), "Game", "mgba")[0])
        val quick = listState(FileFolder(tmp.root), "Game", StateKind.Slot(1), "mgba")
        assertEquals(StateListing.OtherCore("Gambatte"), quick)
    }

    @Test
    fun `the same core written at the other width is unreadable, not another core`() {
        writeState(FileFolder(tmp.root), "Game", StateKind.Slot(1), stateOf(1, "genesis_plus_gx"))
        writeState(FileFolder(tmp.root), "Game", StateKind.Slot(2), stateOf(2, "genesis_plus_gx-32bit"))
        val listed = listStates(FileFolder(tmp.root), "Game", "genesis_plus_gx-32bit")
        assertTrue(listed[0].listing is StateListing.Unreadable)
        val back = listStates(FileFolder(tmp.root), "Game", "genesis_plus_gx")
        assertTrue(back[1].listing is StateListing.Unreadable)
    }

    @Test
    fun `a state of an unknown core id is unreadable`() {
        writeState(FileFolder(tmp.root), "Game", StateKind.Slot(1), stateOf(1, "nonsense"))
        assertTrue(listStates(FileFolder(tmp.root), "Game", "mgba")[0].listing is StateListing.Unreadable)
    }

    @Test
    fun `a corrupt state is unreadable whatever core runs`() {
        File(tmp.root, "Game.slot1.omstate").writeBytes(byteArrayOf(1, 2, 3))
        assertTrue(listStates(FileFolder(tmp.root), "Game", "gambatte")[0].listing is StateListing.Unreadable)
    }

    @Test
    fun `a read state of another built in core is that core and never loaded`() {
        val dir = FileFolder(tmp.root)
        writeState(dir, "Game", StateKind.Auto, stateOf(1, "gambatte"))
        val read = readState(dir, "Game", StateKind.Auto)
        assertEquals(StateRead.OtherCore("Gambatte"), checkedCore(read, "mgba"))
        assertEquals(read, checkedCore(read, "gambatte"))
    }

    @Test
    fun `a read state of the same core at another width or of an unknown id is unreadable`() {
        val dir = FileFolder(tmp.root)
        writeState(dir, "Game", StateKind.Quick, stateOf(1, "genesis_plus_gx"))
        writeState(dir, "Game", StateKind.Auto, stateOf(2, "nonsense"))
        val quick = checkedCore(readState(dir, "Game", StateKind.Quick), "genesis_plus_gx-32bit")
        val auto = checkedCore(readState(dir, "Game", StateKind.Auto), "mgba")
        assertTrue(quick is StateRead.Unreadable)
        assertTrue(auto is StateRead.Unreadable)
    }

    @Test
    fun `deleting each kind removes that state and leaves the save and the others`() {
        for (kind in allKinds) {
            val root = tmp.newFolder()
            val dir = FileFolder(root)
            writeSave(dir, "Game.srm", byteArrayOf(4, 5, 6))
            for (each in allKinds) {
                writeState(dir, "Game", each, stateOf(1))
            }

            assertEquals(StateDeletion.Deleted, deleteState(dir, "Game", kind))

            assertEquals(StateRead.Missing, readState(dir, "Game", kind))
            assertArrayEquals(byteArrayOf(4, 5, 6), File(root, "Game.srm").readBytes())
            assertEquals(5, allKinds.count { readState(dir, "Game", it) is StateRead.Loaded })
            assertEquals(6, root.list()!!.size)
        }
    }

    @Test
    fun `deleting an empty state reports it missing`() {
        assertEquals(StateDeletion.Missing, deleteState(FileFolder(tmp.root), "Game", StateKind.Quick))
    }

    @Test
    fun `a leftover backup or complete copy does not bring a deleted state back`() {
        val name = "Game.slot1.omstate"
        for (leftover in listOf(previousName(name), completeName(name), tempName(name))) {
            val root = tmp.newFolder()
            val dir = FileFolder(root)
            writeState(dir, "Game", StateKind.Slot(1), stateOf(1))
            File(root, leftover).writeBytes(encodeStateFile(stateOf(9)))

            assertEquals(StateDeletion.Deleted, deleteState(dir, "Game", StateKind.Slot(1)))

            assertEquals(StateRead.Missing, readState(dir, "Game", StateKind.Slot(1)))
            assertEquals(emptyList<String>(), root.list()!!.toList())
        }
    }

    @Test
    fun `a leftover backup alone is deleted with its state`() {
        val name = "Game.auto.omstate"
        File(tmp.root, previousName(name)).writeBytes(encodeStateFile(stateOf(9)))
        val dir = FileFolder(tmp.root)

        assertEquals(StateDeletion.Deleted, deleteState(dir, "Game", StateKind.Auto))

        assertEquals(StateRead.Missing, readState(dir, "Game", StateKind.Auto))
        assertEquals(emptyList<String>(), tmp.root.list()!!.toList())
    }

    @Test
    fun `a failing delete reports failure and keeps the state`() {
        val dir = FileFolder(tmp.root)
        writeState(dir, "Game", StateKind.Quick, stateOf(3))

        val result = deleteState(FaultyFolder(dir, failAt = 1), "Game", StateKind.Quick)

        assertTrue(result is StateDeletion.Failed)
        assertEquals(3L, marker(readState(dir, "Game", StateKind.Quick)))
    }

    @Test
    fun `an unlistable folder fails the delete`() {
        val dir = FaultyFolder(FileFolder(tmp.root), listingFails = true)
        assertTrue(deleteState(dir, "Game", StateKind.Quick) is StateDeletion.Failed)
    }

    @Test
    fun `deleting a slot of a game named like a save keeps the save`() {
        val dir = FileFolder(tmp.root)
        writeState(dir, "Game.srm", StateKind.Quick, stateOf(1))
        writeSave(dir, "Game.srm", byteArrayOf(7))

        assertEquals(StateDeletion.Deleted, deleteState(dir, "Game.srm", StateKind.Quick))

        assertArrayEquals(byteArrayOf(7), File(tmp.root, "Game.srm").readBytes())
        assertFalse(File(tmp.root, "Game.srm.quick.omstate").exists())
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

    @Test
    fun `restart resumes the autosave although the save RAM differs`() {
        val autosave = autosave(atStart = other, atWrite = other)
        assertEquals(ResumeDecision.Resume(autosave.file), decideRestart(autosave, SaveRead.Loaded(saved)))
    }

    @Test
    fun `restart starts from the save when there is no autosave`() {
        assertEquals(ResumeDecision.StartFromSave, decideRestart(StateRead.Missing, SaveRead.Loaded(saved)))
    }

    private fun autosaveOf(coreId: String) =
        StateRead.Loaded(StateFile(coreId, 1L, null, null, ByteArray(0), byteArrayOf(1)))

    @Test
    fun `reports an autosave of another core, not an unreadable one`() {
        val decision = decideResume(true, StateRead.OtherCore("Gambatte"), SaveRead.Loaded(saved))
        assertEquals(ResumeDecision.AutosaveOtherCore("Gambatte"), decision)
    }

    @Test
    fun `an autosave of another core changes nothing when the switch is off`() {
        val decision = decideResume(false, StateRead.OtherCore("mGBA"), SaveRead.Loaded(saved))
        assertEquals(ResumeDecision.StartFromSave, decision)
    }

    @Test
    fun `an autosave of another core is reported even when the save RAM is unreadable or missing`() {
        val other = StateRead.OtherCore("mGBA")
        val expected = ResumeDecision.AutosaveOtherCore("mGBA")
        assertEquals(expected, decideResume(true, other, SaveRead.Missing))
        assertEquals(expected, decideResume(true, other, SaveRead.Unreadable(IOException("bad"))))
    }

    @Test
    fun `restart from an autosave of another core starts from the save and says so`() {
        val decision = decideRestart(StateRead.OtherCore("Gambatte"), SaveRead.Loaded(saved))
        assertEquals(ResumeDecision.AutosaveOtherCore("Gambatte"), decision)
    }

    @Test
    fun `an autosave of the running core is still resumed`() {
        val read = checkedCore(autosaveOf("mgba"), "mgba")
        assertEquals(ResumeDecision.Resume((read as StateRead.Loaded).file), decideResume(true, read, SaveRead.Missing))
    }
}
