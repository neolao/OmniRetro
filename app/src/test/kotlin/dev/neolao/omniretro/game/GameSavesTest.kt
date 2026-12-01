package dev.neolao.omniretro.game

import dev.neolao.omniretro.folder.FaultyFolder
import dev.neolao.omniretro.folder.FileFolder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class GameSavesTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun dir(name: String): File = File(tmp.root, name).apply { mkdirs() }

    private fun saves() = GameSaves("game.srm", FileFolder(dir("aside")))

    private fun saved(dir: String): ByteArray {
        val files = dir(dir).listFiles()!!.filter { it.isFile }
        return if (dir == "aside") files.single().readBytes() else File(dir(dir), "game.srm").readBytes()
    }

    private fun names(dir: String): Set<String> = dir(dir).list()!!.toSet()

    private val first = byteArrayOf(1, 2)

    @Test
    fun `a started session writes the save memory and reports it saved`() =
        runBlocking {
            val saves = saves()
            saves.start(FileFolder(dir("main")), null)
            saves.markStarted()
            assertEquals(SaveOutcome.Saved, saves.save { first })
            assertArrayEquals(first, saved("main"))
        }

    @Test
    fun `the save memory a save took is kept for the state written with it`() =
        runBlocking {
            val saves = saves()
            saves.start(FileFolder(dir("main")), null)
            saves.markStarted()
            saves.save { first }
            assertArrayEquals(first, saves.lastSaveRam)
            saves.save { delay(Long.MAX_VALUE).let { first } }
            assertNull(saves.lastSaveRam)
        }

    @Test
    fun `nothing is read or written before the game rendered a frame`() =
        runBlocking {
            val saves = saves()
            saves.start(FileFolder(dir("main")), null)
            assertEquals(SaveOutcome.Saved, saves.save { first })
            assertTrue(names("main").isEmpty())
        }

    @Test
    fun `a core that does not answer in time fails the save and writes nothing`() =
        runBlocking {
            val saves = saves()
            saves.start(FileFolder(dir("main")), null)
            saves.markStarted()
            val outcome = saves.save { delay(Long.MAX_VALUE).let { first } }
            assertTrue(outcome is SaveOutcome.ShowWriteFailed)
            assertTrue(names("main").isEmpty())
        }

    @Test
    fun `a core that throws fails the save with its error and writes nothing`() =
        runBlocking {
            val saves = saves()
            saves.start(FileFolder(dir("main")), null)
            saves.markStarted()
            val outcome = saves.save { throw IllegalStateException("core gone") }
            assertEquals("core gone", (outcome as SaveOutcome.ShowWriteFailed).cause.message)
            assertTrue(names("main").isEmpty())
        }

    @Test
    fun `a cancellation is not turned into a failed save`() {
        val saves = saves()
        saves.start(FileFolder(dir("main")), null)
        saves.markStarted()
        try {
            runBlocking { saves.save { throw CancellationException("cancelled") } }
            fail("expected a CancellationException")
        } catch (expected: CancellationException) {
            assertTrue(names("main").isEmpty())
        }
    }

    @Test
    fun `a failed write is reported and a retry saves`() =
        runBlocking {
            val saves = saves()
            saves.start(FaultyFolder(FileFolder(dir("main")), failAt = 1), null)
            saves.markStarted()
            assertTrue(saves.save { first } is SaveOutcome.ShowWriteFailed)
            assertTrue(names("main").isEmpty())
            assertEquals(SaveOutcome.Saved, saves.save { first })
            assertArrayEquals(first, saved("main"))
        }

    @Test
    fun `a save changed elsewhere is kept, warned once, and the session bytes are set aside`() =
        runBlocking {
            File(dir("main"), "game.srm").writeBytes(byteArrayOf(7))
            val saves = saves()
            saves.start(FileFolder(dir("main")), byteArrayOf(5))
            saves.markStarted()
            assertEquals(SaveOutcome.ShowConflict, saves.save { first })
            assertEquals(SaveOutcome.Saved, saves.save { byteArrayOf(3) })
            assertArrayEquals(byteArrayOf(7), saved("main"))
            assertArrayEquals(byteArrayOf(3), saved("aside"))
        }

    @Test
    fun `moving to a folder that holds another save of the game warns and leaves it untouched`() =
        runBlocking {
            File(dir("other"), "game.srm").writeBytes(byteArrayOf(7))
            val saves = saves()
            saves.start(FileFolder(dir("main")), null)
            saves.markStarted()
            assertTrue(saves.moveTo(FileFolder(dir("other"))))
            assertEquals(SaveOutcome.ShowConflict, saves.save { first })
            assertArrayEquals(byteArrayOf(7), saved("other"))
            assertArrayEquals(first, saved("aside"))
            assertTrue(names("main").isEmpty())
        }

    @Test
    fun `moving to an empty folder carries the session there`() =
        runBlocking {
            val saves = saves()
            saves.start(FaultyFolder(FileFolder(dir("main")), failAt = 1), null)
            saves.markStarted()
            assertTrue(saves.save { first } is SaveOutcome.ShowWriteFailed)
            assertTrue(saves.moveTo(FileFolder(dir("other"))))
            assertEquals(SaveOutcome.Saved, saves.save { first })
            assertArrayEquals(first, saved("other"))
            assertTrue(names("main").isEmpty())
        }

    @Test
    fun `a session that was never started cannot be moved`() {
        assertEquals(false, saves().moveTo(FileFolder(dir("other"))))
    }

    @Test
    fun `playing without saving writes nothing anywhere`() =
        runBlocking {
            val saves = saves()
            saves.playWithoutSaving()
            saves.markStarted()
            assertEquals(SaveOutcome.Saved, saves.save { first })
            assertTrue(names("main").isEmpty())
            assertTrue(names("aside").isEmpty())
        }
}
