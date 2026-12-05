package dev.neolao.omniretro

import android.content.Context
import dev.neolao.omniretro.home.BackupRow
import dev.neolao.omniretro.home.BackupsLoad
import dev.neolao.omniretro.home.GameBackupsSource
import dev.neolao.omniretro.home.RestoreOutcome
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.save.SaveOpening
import dev.neolao.omniretro.save.SaveRestore
import dev.neolao.omniretro.save.backupsFolder
import dev.neolao.omniretro.save.gameName
import dev.neolao.omniretro.save.listBackups
import dev.neolao.omniretro.save.openSaveFolder
import dev.neolao.omniretro.save.restoreSave
import dev.neolao.omniretro.save.saveFileName
import dev.neolao.omniretro.save.saveLock
import dev.neolao.omniretro.settings.saveRoot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

/** Lists and restores a game's save backups (app-private `backups/<system>`), on the IO dispatcher under the save lock. */
class LibraryBackups(
    private val context: Context,
) : GameBackupsSource {
    override suspend fun load(game: Game): BackupsLoad =
        withContext(Dispatchers.IO) {
            saveLock.withLock {
                try {
                    val folder = backupsFolder(context.filesDir, game.system, create = false)
                    if (folder == null) {
                        BackupsLoad.Rows(emptyList())
                    } else {
                        val listed = listBackups(folder, saveFileName(gameName(game.fileName)))
                        BackupsLoad.Rows(listed.map { BackupRow(it.name, formatTakenAt(it.takenAt), it.size) })
                    }
                } catch (e: IOException) {
                    BackupsLoad.Unreachable
                }
            }
        }

    override suspend fun restore(
        game: Game,
        backupName: String,
    ): RestoreOutcome =
        withContext(Dispatchers.IO) {
            saveLock.withLock { restoreBlocking(game, backupName) }
        }

    private fun restoreBlocking(
        game: Game,
        backupName: String,
    ): RestoreOutcome {
        val saveName = saveFileName(gameName(game.fileName))
        val opening = openSaveFolder(saveRoot(context), game.system, saveName)
        if (opening !is SaveOpening.Ready) {
            return RestoreOutcome.Unreachable
        }
        try {
            val backups = backupsFolder(context.filesDir, game.system, create = false)
            if (backups == null) {
                return RestoreOutcome.Failed
            }
            val result = restoreSave(opening.saves, backups, saveName, backupName)
            if (result != SaveRestore.Restored) {
                return RestoreOutcome.Failed
            }
            return RestoreOutcome.Restored
        } catch (e: IOException) {
            return RestoreOutcome.Failed
        }
    }
}
