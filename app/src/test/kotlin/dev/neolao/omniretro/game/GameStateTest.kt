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
}
