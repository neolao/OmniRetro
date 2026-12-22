package dev.neolao.omniretro.game

import dev.neolao.omniretro.folder.FileFolder
import dev.neolao.omniretro.state.StateFile
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class GameStateTest {
    @Test
    fun `a running game receives the gamepad`() {
        assertTrue(GameState.Running.forwardsToCore())
    }

    @Test
    fun `the pause menu does not receive the gamepad for the core`() {
        assertFalse(GameState.Paused.forwardsToCore())
    }

    @Test
    fun `loading and the problem screens do not forward the gamepad`() {
        val others =
            listOf(
                GameState.Loading,
                GameState.WaitingForGamepad,
                GameState.Error,
                GameState.SaveUnreadable,
                GameState.SaveWriteFailed,
                GameState.FolderUnavailable,
                GameState.SaveConflict,
                GameState.SaveBackupFailed,
                GameState.SaveRejected(wiped = false, fileSize = 1, coreSize = 2),
                GameState.ChooseProgress(autosave = stateFile(), saveModified = null, loaded = null),
                GameState.ConvertDsv(saves = FileFolder(File(".")), raw = ByteArray(0)),
            )
        for (state in others) {
            assertFalse("$state", state.forwardsToCore())
        }
    }

    @Test
    fun `leaving a running game releases the pad`() {
        assertTrue(releasesPad(GameState.Running, GameState.Paused))
        assertTrue(releasesPad(GameState.Running, GameState.SaveWriteFailed))
        assertTrue(releasesPad(GameState.Running, GameState.SaveRejected(wiped = true, fileSize = 1, coreSize = 2)))
    }

    @Test
    fun `staying in or entering a running game does not release the pad`() {
        assertFalse(releasesPad(GameState.Running, GameState.Running))
        assertFalse(releasesPad(GameState.Paused, GameState.Running))
    }

    @Test
    fun `moving between screens that do not forward the pad does not release it`() {
        assertFalse(releasesPad(GameState.Paused, GameState.SaveConflict))
        assertFalse(releasesPad(GameState.Loading, GameState.Error))
    }

    @Test
    fun `a game that waits for a gamepad releases the pad it was playing with`() {
        assertTrue(releasesPad(GameState.Running, GameState.WaitingForGamepad))
    }

    @Test
    fun `a television waits for a gamepad when none plays port 0`() {
        val pads = PlayerPads(2)
        assertTrue(mustWaitForGamepad(television = true, pads = pads))
    }

    @Test
    fun `a television plays when a numbered pad plays port 0`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 1))
        assertFalse(mustWaitForGamepad(television = true, pads = pads))
    }

    @Test
    fun `a television waits when the only pad has no controller number`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 0))
        assertTrue(mustWaitForGamepad(television = true, pads = pads))
    }

    @Test
    fun `a television waits again when the pad of port 0 leaves`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 1))
        pads.sync(emptyMap())
        assertTrue(mustWaitForGamepad(television = true, pads = pads))
    }

    @Test
    fun `a phone never waits for a gamepad`() {
        assertFalse(mustWaitForGamepad(television = false, pads = PlayerPads(2)))
    }

    private fun stateFile() = StateFile("core", 0L, null, null, ByteArray(0), ByteArray(0))

    @Test
    fun `the engine runs while the game runs or loads`() {
        assertTrue(GameState.Running.runsEngine())
        assertTrue(GameState.Loading.runsEngine())
    }

    @Test
    fun `every screen that replaces the game freezes the engine`() {
        val screens =
            listOf(
                GameState.Paused,
                GameState.WaitingForGamepad,
                GameState.Error,
                GameState.SaveUnreadable,
                GameState.SaveWriteFailed,
                GameState.FolderUnavailable,
                GameState.SaveConflict,
                GameState.SaveBackupFailed,
                GameState.SaveRejected(wiped = false, fileSize = 1, coreSize = 2),
                GameState.ChooseProgress(autosave = stateFile(), saveModified = null, loaded = null),
                GameState.ConvertDsv(saves = FileFolder(File(".")), raw = ByteArray(0)),
            )
        for (state in screens) {
            assertFalse("$state", state.runsEngine())
        }
    }

    @Test
    fun `the game has started while it runs, is paused or waits for a gamepad`() {
        for (state in listOf(GameState.Running, GameState.Paused, GameState.WaitingForGamepad)) {
            assertTrue("$state", state.hasStarted())
        }
    }

    @Test
    fun `the game has not started while it loads or shows a problem`() {
        for (state in listOf(GameState.Loading, GameState.Error, GameState.SaveWriteFailed, GameState.SaveConflict)) {
            assertFalse("$state", state.hasStarted())
        }
    }
}
