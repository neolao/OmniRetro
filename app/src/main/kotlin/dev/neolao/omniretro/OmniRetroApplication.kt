package dev.neolao.omniretro

import android.app.Application
import android.util.Log
import dev.neolao.omniretro.library.GameDatabase
import dev.neolao.omniretro.library.Library
import dev.neolao.omniretro.library.countPlayable
import dev.neolao.omniretro.library.readIndexFile
import dev.neolao.omniretro.library.scanLibrary
import dev.neolao.omniretro.library.visibleGames
import dev.neolao.omniretro.library.writeIndexFile
import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import dev.neolao.omniretro.settings.Settings
import dev.neolao.omniretro.settings.romFolderSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File

private const val LOG_TAG = "OmniRetro"

class OmniRetroApplication : Application() {
    private val databases by lazy {
        KNOWN_SYSTEMS.associateWith { system -> assets.open("gamedb/$system.tsv").use { GameDatabase.parse(it) } }
    }

    private fun indexFile() = File(filesDir, "library/index.tsv")

    private fun romFolders() = Settings(this).romFolderUris.map { romFolderSource(contentResolver, it) }

    /** The games of the ROM folders. */
    val library: Library by lazy {
        Library(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            load = { readIndexFile(indexFile()) },
            save = { writeIndexFile(indexFile(), it) },
            romFolders = ::romFolders,
            gamesOf = { visibleGames(it, databases, KNOWN_SYSTEMS) },
            countOf = { countPlayable(it, KNOWN_SYSTEMS) },
            scan = ::scanLibrary,
            onError = { Log.w(LOG_TAG, "Cannot save the library index", it) },
        )
    }

    /** The tree of the ROM folder [folderId], null when it is no longer one. */
    fun romFolderTree(folderId: String) = romFolders().firstOrNull { it.id == folderId }?.tree
}
