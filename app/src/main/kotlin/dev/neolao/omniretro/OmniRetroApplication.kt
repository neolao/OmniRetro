package dev.neolao.omniretro

import android.app.Application
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import dev.neolao.omniretro.cover.MissingCovers
import dev.neolao.omniretro.library.GameDatabase
import dev.neolao.omniretro.library.GameRecordStore
import dev.neolao.omniretro.library.Library
import dev.neolao.omniretro.library.StoredRecords
import dev.neolao.omniretro.library.countPlayable
import dev.neolao.omniretro.library.decodeRecords
import dev.neolao.omniretro.library.encodeRecords
import dev.neolao.omniretro.library.readIndexFile
import dev.neolao.omniretro.library.scanLibrary
import dev.neolao.omniretro.library.visibleGames
import dev.neolao.omniretro.library.writeIndexFile
import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import dev.neolao.omniretro.save.saveLock
import dev.neolao.omniretro.settings.Settings
import dev.neolao.omniretro.settings.romFolderSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File
import java.io.IOException

private const val LOG_TAG = "OmniRetro"
private const val RECORDS_FILE = "game_records"
private const val FAVORITES_KEY = "favorites"
private const val HISTORY_KEY = "history"
private const val COVERS_CACHE_DIR = "covers"
private const val COVERS_CACHE_BYTES = 100L * 1024 * 1024

class OmniRetroApplication :
    Application(),
    ImageLoaderFactory {
    /** The cover urls answered "not found" since the process started. */
    val missingCovers = MissingCovers()

    /** The one image loader of the app: covers are kept on disk whatever the server's cache headers say. */
    override fun newImageLoader(): ImageLoader =
        ImageLoader
            .Builder(this)
            .respectCacheHeaders(false)
            .diskCache {
                DiskCache
                    .Builder()
                    .directory(File(cacheDir, COVERS_CACHE_DIR))
                    .maxSizeBytes(COVERS_CACHE_BYTES)
                    .build()
            }.build()

    override fun onCreate() {
        super.onCreate()
        saveLock.useLockFile(File(filesDir, "save.lock"))
    }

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

    /** The favorites and launch history, kept in their own preferences file apart from the rebuildable index. */
    val records: GameRecordStore by lazy {
        val preferences = getSharedPreferences(RECORDS_FILE, MODE_PRIVATE)
        GameRecordStore(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            load = {
                val stored =
                    StoredRecords(
                        preferences.getString(FAVORITES_KEY, "").orEmpty(),
                        preferences.getString(HISTORY_KEY, "").orEmpty(),
                    )
                decodeRecords(stored) { Log.w(LOG_TAG, "Skipped a garbled game record: $it") }
            },
            save = {
                val stored = encodeRecords(it)
                val written =
                    preferences
                        .edit()
                        .putString(FAVORITES_KEY, stored.favorites)
                        .putString(HISTORY_KEY, stored.history)
                        .commit()
                if (!written) {
                    throw IOException("Cannot write the game records")
                }
            },
            onError = { Log.w(LOG_TAG, "Cannot load or save the game records", it) },
        )
    }

    /** The tree of the ROM folder [folderId], null when it is no longer one. */
    fun romFolderTree(folderId: String) = romFolders().firstOrNull { it.id == folderId }?.tree
}
