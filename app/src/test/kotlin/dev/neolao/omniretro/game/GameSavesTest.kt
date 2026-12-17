package dev.neolao.omniretro.game

import dev.neolao.omniretro.folder.FaultyFolder
import dev.neolao.omniretro.folder.FileFolder
import dev.neolao.omniretro.save.readSave
import dev.neolao.omniretro.state.ResumeDecision
import dev.neolao.omniretro.state.StateKind
import dev.neolao.omniretro.state.StateRead
import dev.neolao.omniretro.state.decideResume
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

private const val SHORT_TIMEOUT_MS = 50L

class GameSavesTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun dir(name: String): File = File(tmp.root, name).apply { mkdirs() }

    private fun saves() = GameSaves("game.srm", FileFolder(dir("aside")), FileFolder(dir("backups")), SHORT_TIMEOUT_MS)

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
            assertEquals(SaveOutcome.Saved, saves.save { first }.outcome)
            assertArrayEquals(first, saved("main"))
        }

    @Test
    fun `a save returns the save memory it took and none when the core did not answer`() =
        runBlocking {
            val saves = saves()
            saves.start(FileFolder(dir("main")), null)
            saves.markStarted()
            assertArrayEquals(first, saves.save { first }.saveRam)
            assertNull(saves.save { throw IllegalStateException("core gone") }.saveRam)
        }

    @Test
    fun `the autosave of a save resumes on the save it was taken with`() =
        runBlocking {
            val main = FileFolder(dir("main"))
            val saves = saves()
            saves.start(main, null)
            saves.markStarted()
            val states = GameStates("game", "mgba") { 1_700_000_000_000L }
            states.start(main, null)
            val taken = saves.save { first }
            states.autosave(true, taken.saveRam, null) { byteArrayOf(9) }
            val autosave = states.read(StateKind.Auto)!!
            assertEquals(
                ResumeDecision.Resume((autosave as StateRead.Loaded).file),
                decideResume(true, autosave, readSave(main, "game.srm")),
            )
        }

    @Test
    fun `nothing is read or written before the game rendered a frame`() =
        runBlocking {
            val saves = saves()
            saves.start(FileFolder(dir("main")), null)
            assertEquals(SaveOutcome.Saved, saves.save { first }.outcome)
            assertTrue(names("main").isEmpty())
        }

    @Test
    fun `a core that does not answer in time fails the save and writes nothing`() =
        runBlocking {
            val saves = saves()
            saves.start(FileFolder(dir("main")), null)
            saves.markStarted()
            val result = saves.save { delay(Long.MAX_VALUE).let { first } }
            assertNull(result.saveRam)
            val outcome = result.outcome
            assertTrue(outcome is SaveOutcome.ShowWriteFailed)
            assertTrue(names("main").isEmpty())
        }

    @Test
    fun `a game without save RAM saves nothing and is not a failure`() =
        runBlocking {
            val saves = saves()
            saves.start(FileFolder(dir("main")), null)
            saves.markStarted()
            val result = saves.save { ByteArray(0) }
            assertEquals(SaveOutcome.Saved, result.outcome)
            assertTrue(names("main").isEmpty())
        }

    @Test
    fun `a core that gives no save RAM fails the save and writes nothing`() =
        runBlocking {
            val saves = saves()
            saves.start(FileFolder(dir("main")), null)
            saves.markStarted()
            val result = saves.save { null }
            assertTrue(result.outcome is SaveOutcome.ShowWriteFailed)
            assertTrue(names("main").isEmpty())
        }

    @Test
    fun `a core that throws fails the save with its error and writes nothing`() =
        runBlocking {
            val saves = saves()
            saves.start(FileFolder(dir("main")), null)
            saves.markStarted()
            val outcome = saves.save { throw IllegalStateException("core gone") }.outcome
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
            assertTrue(saves.save { first }.outcome is SaveOutcome.ShowWriteFailed)
            assertTrue(names("main").isEmpty())
            assertEquals(SaveOutcome.Saved, saves.save { first }.outcome)
            assertArrayEquals(first, saved("main"))
        }

    @Test
    fun `a save changed elsewhere is kept, warned once, and the session bytes are set aside`() =
        runBlocking {
            File(dir("main"), "game.srm").writeBytes(byteArrayOf(7))
            val saves = saves()
            saves.start(FileFolder(dir("main")), byteArrayOf(5))
            saves.markStarted()
            val conflict = saves.save { first }
            assertEquals(SaveOutcome.ShowConflict, conflict.outcome)
            assertArrayEquals(first, conflict.saveRam)
            assertEquals(SaveOutcome.Saved, saves.save { byteArrayOf(3) }.outcome)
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
            assertEquals(SaveOutcome.ShowConflict, saves.save { first }.outcome)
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
            assertTrue(saves.save { first }.outcome is SaveOutcome.ShowWriteFailed)
            assertTrue(saves.moveTo(FileFolder(dir("other"))))
            assertEquals(SaveOutcome.Saved, saves.save { first }.outcome)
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
            assertEquals(SaveOutcome.Saved, saves.save { first }.outcome)
            assertTrue(names("main").isEmpty())
            assertTrue(names("aside").isEmpty())
        }

    @Test
    fun `after keepOriginal the save of the game is untouched and the progress is set aside`() =
        runBlocking {
            File(dir("main"), "game.srm").writeBytes(first)
            val saves = saves()
            saves.start(FileFolder(dir("main")), first)
            saves.markStarted()
            saves.keepOriginal()
            val result = saves.save { byteArrayOf(9, 9) }
            assertEquals(SaveOutcome.Saved, result.outcome)
            assertArrayEquals(first, saved("main"))
            assertArrayEquals(byteArrayOf(9, 9), saved("aside"))
        }

    private val blank = ByteArray(2)

    private fun openWindowOver(original: ByteArray): GameSaves {
        File(dir("main"), "game.srm").writeBytes(original)
        val saves = saves()
        saves.start(FileFolder(dir("main")), original)
        saves.markStarted()
        saves.openWipeWindow()
        return saves
    }

    @Test
    fun `a save of wiped bytes while the wipe window is open never touches the original`() =
        runBlocking {
            val saves = openWindowOver(first)
            val result = saves.save { blank }
            assertEquals(SaveOutcome.ShowWiped(fileSize = 2, coreSize = 2), result.outcome)
            assertArrayEquals(first, saved("main"))
            assertTrue(names("aside").isEmpty())
        }

    @Test
    fun `after a wipe the later saves go aside`() =
        runBlocking {
            val saves = openWindowOver(first)
            saves.save { blank }
            assertEquals(SaveOutcome.Saved, saves.save { byteArrayOf(5, 6) }.outcome)
            assertArrayEquals(first, saved("main"))
            assertArrayEquals(byteArrayOf(5, 6), saved("aside"))
        }

    @Test
    fun `the same wiped bytes are written normally once the wipe window is closed`() =
        runBlocking {
            val saves = openWindowOver(first)
            saves.closeWipeWindow()
            assertEquals(SaveOutcome.Saved, saves.save { blank }.outcome)
            assertArrayEquals(blank, saved("main"))
        }

    @Test
    fun `bytes that are not wiped are written normally while the wipe window is open`() =
        runBlocking {
            val saves = openWindowOver(first)
            assertEquals(SaveOutcome.Saved, saves.save { byteArrayOf(1, 8) }.outcome)
            assertArrayEquals(byteArrayOf(1, 8), saved("main"))
        }

    @Test
    fun `a save that could not be backed up is kept, warned once, and the progress is set aside`() =
        runBlocking {
            File(dir("main"), "game.srm").writeBytes(byteArrayOf(5))
            val blocked = File(tmp.root, "backups")
            blocked.delete()
            blocked.writeBytes(byteArrayOf(0))
            val saves = GameSaves("game.srm", FileFolder(dir("aside")), FileFolder(blocked))
            saves.start(FileFolder(dir("main")), byteArrayOf(5))
            saves.markStarted()
            assertEquals(SaveOutcome.ShowBackupFailed, saves.save { first }.outcome)
            assertEquals(SaveOutcome.Saved, saves.save { byteArrayOf(3) }.outcome)
            assertArrayEquals(byteArrayOf(5), saved("main"))
            assertArrayEquals(byteArrayOf(3), saved("aside"))
        }
}
