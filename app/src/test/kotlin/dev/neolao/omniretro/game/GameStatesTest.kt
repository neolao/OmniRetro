package dev.neolao.omniretro.game

import dev.neolao.omniretro.folder.FaultyFolder
import dev.neolao.omniretro.folder.FileFolder
import dev.neolao.omniretro.state.STATE_SLOT_COUNT
import dev.neolao.omniretro.state.StateFile
import dev.neolao.omniretro.state.StateKind
import dev.neolao.omniretro.state.StateListing
import dev.neolao.omniretro.state.StateRead
import dev.neolao.omniretro.state.readState
import dev.neolao.omniretro.state.writeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

private const val NOW = 1_700_000_000_000L

// SHA-256 of bytes 5, 6, 7 and of bytes 1, 2, computed with sha256sum.
private const val HASH_OF_567 = "3774fed6f81e6d77fb664109f8ac3e35088e89722c6c8747166afe631cfcf43a"
private const val HASH_OF_12 = "a12871fee210fb8619291eaea194581cbd2531e4b23759d225f6806923f63222"

class GameStatesTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun dir(name: String): File = File(tmp.root, name).apply { mkdirs() }

    private fun states(coreId: String = "mgba") = GameStates("game", coreId, 50L) { NOW }

    private fun started(
        saved: ByteArray? = byteArrayOf(1, 2),
        coreId: String = "mgba",
    ): GameStates {
        val states = states(coreId)
        states.start(FileFolder(dir("main")), saved)
        return states
    }

    private fun hex(bytes: ByteArray?): String? = bytes?.joinToString("") { "%02x".format(it) }

    private val state = byteArrayOf(3, 4, 5)
    private val png = byteArrayOf(9, 8)
    private val ram = byteArrayOf(5, 6, 7)

    private fun readBack(kind: StateKind): StateFile =
        (readState(FileFolder(dir("main")), "game", kind) as StateRead.Loaded).file

    @Test
    fun `a started game has states available`() {
        assertTrue(started().available)
    }

    @Test
    fun `a slot written then loaded gives back the state bytes`() =
        runBlocking {
            val states = started()
            assertEquals(StateSaving.Saved, states.write(StateKind.Slot(2), png, ram, null) { state })
            val loaded = states.load(StateKind.Slot(2))
            assertArrayEquals(state, (loaded as StateLoading.Loaded).state)
            assertArrayEquals(png, readBack(StateKind.Slot(2)).png)
        }

    @Test
    fun `a write records the disc in the drive, a state without one records none`() =
        runBlocking {
            val states = started()
            states.write(StateKind.Slot(1), png, ram, 1) { state }
            states.write(StateKind.Slot(2), png, ram, null) { state }
            states.autosave(true, ram, 0) { state }

            assertEquals(1, (states.load(StateKind.Slot(1)) as StateLoading.Loaded).disc)
            assertNull((states.load(StateKind.Slot(2)) as StateLoading.Loaded).disc)
            assertEquals(0, (states.load(StateKind.Auto) as StateLoading.Loaded).disc)
        }

    @Test
    fun `a write records the time, the core and the save RAM hashes of the start and of the write`() =
        runBlocking {
            val states = started(saved = byteArrayOf(1, 2))
            states.write(StateKind.Quick, png, ram, null) { state }
            val file = readBack(StateKind.Quick)
            assertEquals(NOW, file.takenAt)
            assertEquals("mgba", file.coreId)
            assertEquals(HASH_OF_12, hex(file.srmAtStart))
            assertEquals(HASH_OF_567, hex(file.srmAtWrite))
        }

    @Test
    fun `no save RAM at start or at write records no hash`() =
        runBlocking {
            val states = started(saved = null)
            states.write(StateKind.Quick, png, byteArrayOf(), null) { state }
            val file = readBack(StateKind.Quick)
            assertNull(file.srmAtStart)
            assertNull(file.srmAtWrite)
        }

    @Test
    fun `a core that does not answer in time fails the write and writes nothing`() =
        runBlocking {
            val outcome = started().write(StateKind.Quick, png, ram, null) { delay(Long.MAX_VALUE).let { state } }
            assertTrue(outcome is StateSaving.Failed)
            assertTrue(dir("main").list()!!.isEmpty())
        }

    @Test
    fun `a core that gives no state fails the write and writes nothing`() =
        runBlocking {
            val outcome = started().write(StateKind.Quick, png, ram, null) { null }
            assertTrue(outcome is StateSaving.Failed)
            assertTrue(dir("main").list()!!.isEmpty())
        }

    @Test
    fun `a core that throws fails the write with its error`() =
        runBlocking {
            val outcome = started().write(StateKind.Quick, png, ram, null) { throw IllegalStateException("core gone") }
            assertEquals("core gone", (outcome as StateSaving.Failed).cause.message)
        }

    @Test
    fun `a folder that fails the write fails it and keeps the old state`() =
        runBlocking {
            val old = StateFile("mgba", 1, null, null, png, byteArrayOf(1))
            writeState(FileFolder(dir("main")), "game", StateKind.Quick, old)
            val states = states()
            states.start(FaultyFolder(FileFolder(dir("main")), failAt = 2), null)
            val outcome = states.write(StateKind.Quick, png, ram, null) { state }
            assertTrue(outcome is StateSaving.Failed)
            assertArrayEquals(byteArrayOf(1), readBack(StateKind.Quick).state)
        }

    @Test
    fun `a state of another core is unreadable`() =
        runBlocking {
            writeState(FileFolder(dir("main")), "game", StateKind.Quick, StateFile("other", 1, null, null, png, state))
            val states = started()
            assertTrue(states.load(StateKind.Quick) is StateLoading.Unreadable)
            assertTrue(states.read(StateKind.Quick) is StateRead.Unreadable)
        }

    @Test
    fun `a missing state loads as missing`() =
        runBlocking {
            assertEquals(StateLoading.Missing, started().load(StateKind.Slot(1)))
        }

    @Test
    fun `without a folder states are unavailable`() =
        runBlocking {
            val states = states()
            states.playWithoutSaving()
            assertEquals(StateSaving.Unavailable, states.write(StateKind.Quick, png, ram, null) { state })
            assertEquals(StateLoading.Unavailable, states.load(StateKind.Quick))
            assertNull(states.read(StateKind.Auto))
            assertNull(states.slots())
            assertFalse(states.available)
        }

    @Test
    fun `the slots list their state or their absence`() =
        runBlocking {
            val states = started()
            states.write(StateKind.Slot(3), png, ram, null) { state }
            val slots = states.slots()!!
            assertEquals(STATE_SLOT_COUNT, slots.size)
            assertTrue(slots[0] is StateListing.Missing)
            assertTrue(slots[2] is StateListing.Present)
        }

    @Test
    fun `an autosave is written only when asked`() =
        runBlocking {
            val states = started()
            assertEquals(StateSaving.Skipped, states.autosave(false, ram, null) { state })
            assertTrue(dir("main").list()!!.isEmpty())
            assertEquals(StateSaving.Saved, states.autosave(true, ram, null) { state })
            val file = readBack(StateKind.Auto)
            assertEquals(0, file.png.size)
            assertArrayEquals(state, file.state)
        }

    @Test
    fun `after a move of the folder states go to the new folder`() =
        runBlocking {
            val states = started()
            states.moveTo(FileFolder(dir("other")))
            states.write(StateKind.Quick, png, ram, null) { state }
            assertTrue(dir("main").list()!!.isEmpty())
            assertEquals(1, dir("other").list()!!.size)
        }

    @Test
    fun `a state written by another built in core is that core, kept, and never loaded`() =
        runBlocking {
            val gambatte = started(coreId = "gambatte")
            gambatte.write(StateKind.Quick, png, ram, null) { state }
            gambatte.write(StateKind.Slot(1), png, ram, null) { state }
            val mgba = states("mgba")
            mgba.start(FileFolder(dir("main")), null)

            assertEquals(StateRead.OtherCore("Gambatte"), mgba.read(StateKind.Quick))
            assertEquals(StateListing.OtherCore("Gambatte"), mgba.listing(StateKind.Quick))
            assertEquals(StateListing.OtherCore("Gambatte"), mgba.slots()?.get(0))
            assertTrue(mgba.load(StateKind.Quick) is StateLoading.Unreadable)
            assertArrayEquals(state, readBack(StateKind.Quick).state)
        }
}
