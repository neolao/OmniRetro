package dev.neolao.omniretro

import android.app.Application
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import dev.neolao.omniretro.bios.BIOS_CATALOG
import dev.neolao.omniretro.bios.Bios
import dev.neolao.omniretro.bios.BiosEntry
import dev.neolao.omniretro.bios.BiosSnapshot
import dev.neolao.omniretro.bios.BiosStatus
import dev.neolao.omniretro.bios.biosOpener
import dev.neolao.omniretro.bios.indexForBios
import dev.neolao.omniretro.bios.isBios
import dev.neolao.omniretro.bios.mayBeBios
import dev.neolao.omniretro.bios.refreshBios
import dev.neolao.omniretro.bios.systemDirectory
import dev.neolao.omniretro.cover.CoverAsker
import dev.neolao.omniretro.cover.CoverFetcher
import dev.neolao.omniretro.cover.CoverSearch
import dev.neolao.omniretro.cover.KeptCovers
import dev.neolao.omniretro.cover.LibraryCoverSearch
import dev.neolao.omniretro.cover.LookupMemory
import dev.neolao.omniretro.cover.MissingCovers
import dev.neolao.omniretro.cover.RequestGate
import dev.neolao.omniretro.cover.checkLibretroCover
import dev.neolao.omniretro.cover.downloadImage
import dev.neolao.omniretro.cover.lookupCover
import dev.neolao.omniretro.cover.searchGames
import dev.neolao.omniretro.library.ArcadeList
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.library.GameDatabase
import dev.neolao.omniretro.library.GameKey
import dev.neolao.omniretro.library.GameRecordStore
import dev.neolao.omniretro.library.Library
import dev.neolao.omniretro.library.SerialDatabase
import dev.neolao.omniretro.library.StoredRecords
import dev.neolao.omniretro.library.countPlayable
import dev.neolao.omniretro.library.decodeRecords
import dev.neolao.omniretro.library.encodeRecords
import dev.neolao.omniretro.library.readIndexFile
import dev.neolao.omniretro.library.referencesBeside
import dev.neolao.omniretro.library.scanLibrary
import dev.neolao.omniretro.library.titlesByKey
import dev.neolao.omniretro.library.visibleGames
import dev.neolao.omniretro.library.writeIndexFile
import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import dev.neolao.omniretro.rom.SERIAL_SYSTEMS
import dev.neolao.omniretro.save.saveLock
import dev.neolao.omniretro.settings.Settings
import dev.neolao.omniretro.settings.readBiosFolder
import dev.neolao.omniretro.settings.romFolderSource
import dev.neolao.omniretro.sync.SaveSync
import dev.neolao.omniretro.sync.saveSyncOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException

private const val LOG_TAG = "OmniRetro"
private const val RECORDS_FILE = "game_records"
private const val FAVORITES_KEY = "favorites"
private const val HISTORY_KEY = "history"
private const val COVERS_CACHE_DIR = "covers"
private const val COVER_LOOKUP_GAP_MS = 1_200L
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

    private val serials by lazy {
        SERIAL_SYSTEMS.associateWith { system ->
            assets.open("gamedb/serial-$system.tsv").use { SerialDatabase.parse(it) }
        }
    }

    val arcadeList by lazy { assets.open("gamedb/arcade.tsv").use { ArcadeList.parse(it) } }

    /** From the saved index; blocking, call off the main thread. */
    fun libraryTitles(): Map<GameKey, String> =
        titlesByKey(readIndexFile(indexFile()), databases, serials, KNOWN_SYSTEMS)

    private fun indexFile() = File(filesDir, "library/index.tsv")

    private fun romFolders() = Settings(this).romFolderUris.map { romFolderSource(contentResolver, it) }

    private fun isBiosFile(
        fileName: String,
        size: Long,
        crc: Long,
    ) = isBios(BIOS_CATALOG, fileName, size, crc)

    /** Null in the standard build, which has no sync of its own. */
    val saveSync: SaveSync? by lazy { saveSyncOf(this) }

    val library: Library by lazy {
        Library(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            load = { readIndexFile(indexFile()) },
            save = { writeIndexFile(indexFile(), it) },
            romFolders = ::romFolders,
            gamesOf = { visibleGames(it, databases, serials, KNOWN_SYSTEMS, ::isBiosFile) },
            countOf = { countPlayable(it, KNOWN_SYSTEMS, ::isBiosFile) },
            scan = {
                folders,
                previous,
                onEntry,
                ->
                scanLibrary(
                    folders,
                    previous,
                    { name, size -> mayBeBios(BIOS_CATALOG, name, size) },
                    { key -> arcadeList.game(key) != null },
                    onEntry,
                )
            },
            onError = { Log.w(LOG_TAG, "Cannot save the library index", it) },
        )
    }

    /** The BIOS files found in the BIOS folder and the ROM folders, copied for the cores; see [keepBiosCurrent]. */
    val bios: Bios by lazy {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val holder = Bios(scope, ::computeBios) { Log.w(LOG_TAG, "Cannot refresh the BIOS files", it) }
        // The scan saves the index before it ends: each end of a scan is a new look at the ROM folders.
        scope.launch {
            library.state.map { it.completedScans }.distinctUntilChanged().drop(1).collect {
                holder.requestRefresh()
            }
        }
        holder
    }

    /** Looks for the BIOS files now and after each library scan. The home screen calls it once per launch. */
    fun keepBiosCurrent() = bios.requestRefresh()

    private fun computeBios(previous: Map<BiosEntry, BiosStatus>): BiosSnapshot {
        val sources = romFolders()
        val index = indexForBios(readIndexFile(indexFile()), sources.map { it.id }.toSet())
        val folder = readBiosFolder(this, BIOS_CATALOG)
        val open = biosOpener(folder.tree) { id -> sources.firstOrNull { it.id == id }?.tree }
        val outcome = refreshBios(BIOS_CATALOG, index, folder.outcome.pass, previous, systemDirectory(filesDir), open)
        return BiosSnapshot(outcome, folder.outcome.state)
    }

    /** On this device only: neither synced nor in an exported config. */
    val customCovers: KeptCovers by lazy {
        KeptCovers(File(filesDir, "custom-covers"), CoroutineScope(SupervisorJob() + Dispatchers.IO))
    }

    /** The covers found on ScreenScraper, on this device only, until the player deletes them. */
    val fetchedCovers: KeptCovers by lazy {
        KeptCovers(File(filesDir, "fetched-covers"), CoroutineScope(SupervisorJob() + Dispatchers.IO))
    }

    /** Shared by every ScreenScraper request, images included. */
    private val screenScraperGate = RequestGate { delay(COVER_LOOKUP_GAP_MS) }

    private val lookupMemory by lazy {
        LookupMemory(File(filesDir, "screenscraper-lookups.tsv"), System::currentTimeMillis)
    }

    private suspend fun hasKeptCover(key: GameKey) = customCovers.has(key) || fetchedCovers.has(key)

    private val coverAsker by lazy {
        CoverAsker(
            isKept = ::hasKeptCover,
            lookup = ::lookupCover,
            download = ::downloadImage,
            store = { key, image -> fetchedCovers.set(key, image) },
            gate = screenScraperGate,
            memory = lookupMemory,
        )
    }

    val coverFetcher: CoverFetcher by lazy {
        CoverFetcher(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            access = { Settings(this).automaticScreenScraperAccess() },
            asker = coverAsker,
        )
    }

    /** The covers of the whole library, asked on the player's request. */
    val libraryCoverSearch: LibraryCoverSearch by lazy {
        LibraryCoverSearch(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            access = { Settings(this).searchScreenScraperAccess() },
            games = { library.state.value.games },
            missing = missingCovers,
            checkLibretro = ::checkLibretroCover,
            asker = coverAsker,
        )
    }

    val coverSearch: CoverSearch by lazy {
        CoverSearch(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            access = { Settings(this).searchScreenScraperAccess() },
            gate = screenScraperGate,
            memory = lookupMemory,
            searchGames = ::searchGames,
            download = ::downloadImage,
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

    /** What the sheets next to [game] list, as the stored index has them; blocking, call off the main thread. */
    fun indexedReferences(game: Game) = readIndexFile(indexFile()).referencesBeside(game.folderId, game.path)

    /** The ROM folder [folderId], null when it is no longer one; blocking, call off the main thread. */
    fun romFolder(folderId: String) = romFolders().firstOrNull { it.id == folderId }
}
