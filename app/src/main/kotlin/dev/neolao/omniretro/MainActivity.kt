package dev.neolao.omniretro

import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.util.Log
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import dev.neolao.omniretro.bios.BIOS_CATALOG
import dev.neolao.omniretro.bios.BiosGate
import dev.neolao.omniretro.bios.BiosStatus
import dev.neolao.omniretro.bios.CoreGate
import dev.neolao.omniretro.bios.NEOGEO_BIOS_FILE
import dev.neolao.omniretro.bios.checkCore
import dev.neolao.omniretro.bios.checkDiscBios
import dev.neolao.omniretro.bios.discBiosFor
import dev.neolao.omniretro.bios.prepareAssets
import dev.neolao.omniretro.bios.systemDirectory
import dev.neolao.omniretro.bios.usableBios
import dev.neolao.omniretro.cover.keptCoverOf
import dev.neolao.omniretro.external.ExternalChoice
import dev.neolao.omniretro.external.ExternalLaunch
import dev.neolao.omniretro.external.GameLink
import dev.neolao.omniretro.external.externalChoiceOf
import dev.neolao.omniretro.external.externalLaunchOf
import dev.neolao.omniretro.external.installedEmulatorPackages
import dev.neolao.omniretro.folder.ReadTree
import dev.neolao.omniretro.folder.TreeNode
import dev.neolao.omniretro.game.CrashMarker
import dev.neolao.omniretro.game.GameActivity
import dev.neolao.omniretro.game.GameExit
import dev.neolao.omniretro.game.clearCrashMarker
import dev.neolao.omniretro.game.readCrashMarker
import dev.neolao.omniretro.game.showCrashScreen
import dev.neolao.omniretro.game.supportsGles3
import dev.neolao.omniretro.home.ACTION_PLAY_GAME
import dev.neolao.omniretro.home.CrashDialog
import dev.neolao.omniretro.home.LibraryScreen
import dev.neolao.omniretro.home.SHORTCUT_EXTRA_CRC
import dev.neolao.omniretro.home.SHORTCUT_EXTRA_SYSTEM
import dev.neolao.omniretro.home.ShortcutLookup
import dev.neolao.omniretro.home.SlowConsoleDialog
import dev.neolao.omniretro.home.UpdateDialog
import dev.neolao.omniretro.home.UpdateModel
import dev.neolao.omniretro.home.lookupShortcutGame
import dev.neolao.omniretro.home.pinGameShortcut
import dev.neolao.omniretro.home.shortcutKeyOf
import dev.neolao.omniretro.home.tabStepFor
import dev.neolao.omniretro.home.warnsAboutSpeed
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.library.findGame
import dev.neolao.omniretro.library.isIgnoredName
import dev.neolao.omniretro.library.key
import dev.neolao.omniretro.library.prepareArcade
import dev.neolao.omniretro.library.readSheetBytes
import dev.neolao.omniretro.library.siblingsOf
import dev.neolao.omniretro.rom.ARCADE_SYSTEM
import dev.neolao.omniretro.rom.AssetsFailure
import dev.neolao.omniretro.rom.Core
import dev.neolao.omniretro.rom.DiscFile
import dev.neolao.omniretro.rom.RomResolution
import dev.neolao.omniretro.rom.discLaunch
import dev.neolao.omniretro.rom.prepareRom
import dev.neolao.omniretro.rom.readsInPlace
import dev.neolao.omniretro.rom.sheetReferences
import dev.neolao.omniretro.rom.withCore
import dev.neolao.omniretro.save.FolderChoice
import dev.neolao.omniretro.save.gameName
import dev.neolao.omniretro.save.saveLock
import dev.neolao.omniretro.settings.FolderRole
import dev.neolao.omniretro.settings.Settings
import dev.neolao.omniretro.settings.SetupActivity
import dev.neolao.omniretro.settings.ThemeChoice
import dev.neolao.omniretro.settings.chooseSaveFolder
import dev.neolao.omniretro.settings.isDarkTheme
import dev.neolao.omniretro.settings.rememberFolderPicker
import dev.neolao.omniretro.settings.romFolderId
import dev.neolao.omniretro.settings.shouldShowSetup
import dev.neolao.omniretro.ui.EdgeToEdgeBars
import dev.neolao.omniretro.ui.OmniRetroTheme
import dev.neolao.omniretro.ui.SYSTEM_NAMES
import dev.neolao.omniretro.update.CheckOrigin
import dev.neolao.omniretro.update.UpdateEvent
import dev.neolao.omniretro.update.UpdateState
import dev.neolao.omniretro.update.deviceAbi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import android.provider.Settings as AndroidSettings

private const val LOG_TAG = "OmniRetro"

private class Opened(
    val displayName: String,
    /** The name shown to the player: the library title, or the file-derived name outside the library. */
    val title: String,
    /** The name the game's saves and save states carry: the set's name for a disc set, the file's base name otherwise. */
    val saveBaseName: String,
    val resolution: RomResolution,
    /** The library key text of the game, null for a ROM opened from outside the library. */
    val gameKey: String? = null,
)

/** A launch waiting for the player's answer to the slow-console warning of [system]. */
private class SlowWarning(
    val system: String,
    val play: () -> Unit,
)

class MainActivity : ComponentActivity() {
    private val unfocusedTabSteps = MutableSharedFlow<Int>(extraBufferCapacity = 1)

    private var message by mutableStateOf<String?>(null)
    private var saveFolderVersion by mutableIntStateOf(0)
    private var theme by mutableStateOf(ThemeChoice.AUTOMATIC)
    private var romOpening: Job? = null
    private var slowWarning by mutableStateOf<SlowWarning?>(null)
    private var crashed by mutableStateOf<CrashMarker?>(null)
    private val updates: UpdateModel by viewModels()
    private val states by lazy { LibraryStates(this) }
    private val backups by lazy { LibraryBackups(this) }
    private val app get() = application as OmniRetroApplication
    private val library get() = app.library

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        app.keepBiosCurrent()
        theme = Settings(this).theme
        if (shouldShowSetup(savedInstanceState == null, Settings(this).romFolderUris)) {
            startActivity(Intent(this, SetupActivity::class.java))
        }
        if (savedInstanceState == null) {
            openShortcutGame(intent)
        }
        setContent {
            val picker =
                rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                    if (uri != null) {
                        openRom(uri)
                    }
                }
            val folderPicker =
                rememberFolderPicker { uri ->
                    if (uri != null) {
                        saveFolderPicked(uri)
                    }
                }
            val state by library.state.collectAsState()
            var onCheckUpdates: (() -> Unit)? = null
            if (updates.available) {
                onCheckUpdates = { updates.send(UpdateEvent.CheckStarted(CheckOrigin.Manual)) }
            }
            val update = updates.state
            LaunchedEffect(update) {
                if (update is UpdateState.Installing) {
                    openInstaller()
                }
            }
            val records by app.records.records.collectAsState()
            val syncNotice =
                app.saveSync
                    ?.notice
                    ?.collectAsState()
                    ?.value
            val shownMessage = message ?: syncNotice
            val dark = isDarkTheme(theme, isSystemInDarkTheme())
            EdgeToEdgeBars(dark)
            OmniRetroTheme(dark) {
                crashed?.let { marker ->
                    CrashDialog(marker.shownName, onRestart = { restart(marker) }, onDismiss = ::dismissCrash)
                }
                LibraryScreen(
                    state = state,
                    records = records,
                    message = shownMessage,
                    missing = app.missingCovers,
                    onOpenRom = { picker.launch(arrayOf("*/*")) },
                    onLaunch = ::openGame,
                    onToggleFavorite = { app.records.toggleFavorite(it.key) },
                    onAddToHome = ::addToHome,
                    states = states,
                    covers = app.customCovers,
                    fetchedCovers = app.fetchedCovers,
                    coverSearch = app.coverSearch,
                    onFetchCover = app.coverFetcher::request,
                    backups = backups,
                    saveFolderVersion = saveFolderVersion,
                    onChooseSaveFolder = { folderPicker.launch(FolderRole.Save) },
                    theme = theme,
                    onThemeChange = { theme = it },
                    updateState = update,
                    onCheckUpdates = onCheckUpdates,
                    unfocusedTabSteps = unfocusedTabSteps,
                    saveSync = app.saveSync,
                )
                slowWarning?.let { warning ->
                    SlowConsoleDialog(
                        console = stringResource(SYSTEM_NAMES.getValue(warning.system)),
                        onPlay = { dontAskAgain -> playAfterWarning(warning, dontAskAgain) },
                        onCancel = { slowWarning = null },
                    )
                }
                if (crashed == null) {
                    UpdateDialog(
                        state = update,
                        onUpdate = { updates.send(UpdateEvent.UpdateChosen) },
                        onLater = { updates.send(UpdateEvent.Dismissed) },
                        onCancel = updates::cancelDownload,
                        onRetry = { updates.send(UpdateEvent.Retry) },
                        onOpenSettings = ::openInstallSettings,
                    )
                }
            }
        }
    }

    // Reached only when no view took the key: right after launch nothing is focused, so the library never sees L1/R1.
    override fun onKeyDown(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean {
        val step = tabStepFor(keyCode)
        if (step == 0) {
            return super.onKeyDown(keyCode, event)
        }
        unfocusedTabSteps.tryEmit(step)
        return true
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openShortcutGame(intent)
    }

    private fun openShortcutGame(shortcut: Intent) {
        if (shortcut.action != ACTION_PLAY_GAME) {
            return
        }
        if (shortcut.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) {
            return
        }
        val system = shortcut.getStringExtra(SHORTCUT_EXTRA_SYSTEM)
        val crc = shortcut.getStringExtra(SHORTCUT_EXTRA_CRC)
        val key = shortcutKeyOf(system, crc)
        if (key == null) {
            message = getString(R.string.shortcut_invalid)
            return
        }
        val scansBefore = library.state.value.completedScans
        library.requestScan()
        // A later tap, another shortcut or leaving the screen cancels the wait like any launch.
        replaceOpening {
            val lookup =
                library.state
                    .map { lookupShortcutGame(key, it, scansBefore) }
                    .first { it != ShortcutLookup.Wait }
            when (lookup) {
                is ShortcutLookup.Found -> openGame(lookup.game)
                else -> message = getString(R.string.shortcut_game_gone)
            }
        }
    }

    private fun addToHome(game: Game) {
        val kept =
            keptCoverOf(
                app.customCovers.byGame.value[game.key],
                app.fetchedCovers.byGame.value[game.key],
                Settings(this).downloadCovers,
            )
        lifecycleScope.launch {
            if (!pinGameShortcut(
                    this@MainActivity,
                    game,
                    MainActivity::class.java,
                    kept?.file,
                )
            ) {
                message = getString(R.string.shortcut_failed)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (updates.state is UpdateState.PermissionNeeded) {
            updates.send(UpdateEvent.PermissionChecked(canInstall()))
        }
        val marker = readCrashMarker(filesDir)
        val running = gameProcessRunning()
        if (showCrashScreen(marker, running, gameExits())) {
            crashed = marker
            return
        }
        // A marker left by a game that is gone without crashing (force stop), or unreadable: drop it.
        if (!running) {
            clearCrashMarker(filesDir)
        }
    }

    private fun gameProcessRunning(): Boolean {
        val processes = getSystemService(ActivityManager::class.java).runningAppProcesses.orEmpty()
        return processes.any { it.processName.endsWith(":game") }
    }

    /** The exits of game processes; null before Android 11, which keeps no exit records. */
    private fun gameExits(): List<GameExit>? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return null
        }
        val exits = getSystemService(ActivityManager::class.java).getHistoricalProcessExitReasons(packageName, 0, 0)
        return exits.filter { it.processName.endsWith(":game") }.map { GameExit(it.pid, it.reason) }
    }

    private fun dismissCrash() {
        clearCrashMarker(filesDir)
        crashed = null
    }

    private fun restart(marker: CrashMarker) {
        dismissCrash()
        startActivity(GameActivity.restartIntent(this, marker))
    }

    // The folders may have changed since the last look: scan each time the screen comes back. A game that ended comes back here too, its save written.
    override fun onStart() {
        super.onStart()
        app.coverFetcher.resume()
        library.requestScan()
        app.saveSync?.syncAll()
    }

    private fun saveFolderPicked(tree: Uri) {
        lifecycleScope.launch {
            val choice = withContext(Dispatchers.IO) { saveLock.withLock { chooseSaveFolder(this@MainActivity, tree) } }
            if (choice == FolderChoice.Refused) {
                message = getString(R.string.folder_refused)
                return@launch
            }
            saveFolderVersion++
        }
    }

    private fun openRom(uri: Uri) {
        open {
            val displayName = displayNameOf(uri)
            val name = gameName(displayName)
            Opened(displayName, name, name, prepare(uri, displayName))
        }
    }

    private fun openGame(game: Game) {
        val storedId = Settings(this).externalEmulator(game.system)
        val choice = externalChoiceOf(game.system, storedId, installedEmulatorPackages(this))
        when (choice) {
            ExternalChoice.BuiltIn -> open(onPrepared = { app.records.recordLaunch(game.key) }) { prepareGame(game) }
            is ExternalChoice.Missing -> {
                romOpening?.cancel()
                val console = getString(SYSTEM_NAMES.getValue(game.system))
                message = getString(R.string.external_missing, choice.emulator.label, console)
            }
            is ExternalChoice.Launch -> openExternal(game, choice)
        }
    }

    /** Hands the game's own document to the chosen emulator: nothing is copied, prepared or saved here. */
    private fun openExternal(
        game: Game,
        choice: ExternalChoice.Launch,
    ) {
        replaceOpening {
            val documentUri = withContext(Dispatchers.IO) { documentUriOf(game) }
            if (documentUri == null) {
                gameGone()
                return@replaceOpening
            }
            val launch = externalLaunchOf(choice, documentUri.toString())
            try {
                startActivity(externalIntent(launch))
                app.records.recordLaunch(game.key)
            } catch (e: ActivityNotFoundException) {
                Log.w(LOG_TAG, "Cannot start ${choice.emulator.label}", e)
                message = getString(R.string.external_failed, choice.emulator.label)
            } catch (e: SecurityException) {
                Log.w(LOG_TAG, "Cannot start ${choice.emulator.label}", e)
                message = getString(R.string.external_failed, choice.emulator.label)
            }
        }
    }

    /** Runs [opening] as the one game launch in progress, once the previous one has stopped. */
    private fun replaceOpening(opening: suspend () -> Unit) {
        message = null
        slowWarning = null
        val previous = romOpening
        romOpening =
            lifecycleScope.launch {
                // The copy is blocking: wait for the previous one so two copies never write the same file.
                previous?.cancelAndJoin()
                opening()
            }
    }

    private fun gameGone() {
        message = getString(R.string.game_unavailable)
        library.requestScan()
    }

    private fun externalIntent(launch: ExternalLaunch): Intent {
        val documentUri = Uri.parse(launch.documentUri)
        val intent = Intent(launch.action)
        intent.setClassName(launch.packageName, launch.activityClass)
        when (val link = launch.link) {
            GameLink.Data -> intent.data = documentUri
            is GameLink.Extra -> intent.putExtra(link.name, launch.documentUri)
        }
        for ((name, value) in launch.booleanExtras) {
            intent.putExtra(name, value)
        }
        // The clip data grants the link too when the emulator receives it as an extra.
        intent.clipData = ClipData.newRawUri("", documentUri)
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        return intent
    }

    /** The document link of [game] in its ROM folder, null when the folder or the file is gone. */
    private fun documentUriOf(game: Game): Uri? {
        val treeUri = romFolderUriOf(game)
        if (treeUri == null) {
            return null
        }
        val found = gameFileOf(game)
        if (found == null) {
            return null
        }
        val (_, file) = found
        return DocumentsContract.buildDocumentUriUsingTree(Uri.parse(treeUri), file.id)
    }

    private fun romFolderUriOf(game: Game): String? =
        Settings(this).romFolderUris.firstOrNull { romFolderId(it) == game.folderId }

    /** The ROM folder tree of [game] and its file in it, null when the folder or the file is gone. */
    private fun gameFileOf(game: Game): Pair<ReadTree, TreeNode>? {
        val tree = app.romFolder(game.folderId)?.tree
        if (tree == null) {
            return null
        }
        val file =
            try {
                findGame(tree, game.path)
            } catch (e: IOException) {
                Log.w(LOG_TAG, "Cannot look for ${game.path}", e)
                null
            }
        if (file == null) {
            return null
        }
        return Pair(tree, file)
    }

    /** Prepares the game off the main thread; null from [prepareOpened] means the game is gone. */
    private fun open(
        onPrepared: () -> Unit = {},
        prepareOpened: () -> Opened?,
    ) {
        replaceOpening {
            val opened = withContext(Dispatchers.IO) { prepareOpened()?.let(::gateCore) }
            if (opened == null) {
                gameGone()
                return@replaceOpening
            }
            val system = systemOf(opened.resolution)
            if (system != null) {
                app.saveSync?.beforeGame(system, opened.saveBaseName)
                if (withContext(Dispatchers.IO) { warnsBeforeLaunch(system) }) {
                    slowWarning = SlowWarning(system) { startOpened(opened, onPrepared) }
                    return@replaceOpening
                }
            }
            startOpened(opened, onPrepared)
        }
    }

    private fun systemOf(resolution: RomResolution): String? =
        when (resolution) {
            is RomResolution.Prepared -> resolution.system
            is RomResolution.Disc -> resolution.system
            is RomResolution.Failure -> null
        }

    private fun warnsBeforeLaunch(system: String): Boolean =
        warnsAboutSpeed(system, deviceAbi(), Settings(this).slowWarningSilenced(system))

    private fun playAfterWarning(
        warning: SlowWarning,
        dontAskAgain: Boolean,
    ) {
        slowWarning = null
        if (dontAskAgain) {
            lifecycleScope.launch(Dispatchers.IO) { Settings(this@MainActivity).silenceSlowWarning(warning.system) }
        }
        warning.play()
    }

    private fun startOpened(
        opened: Opened,
        onPrepared: () -> Unit,
    ) {
        when (val resolution = opened.resolution) {
            is RomResolution.Prepared -> {
                onPrepared()
                startActivity(
                    GameActivity.intent(
                        this@MainActivity,
                        resolution,
                        opened.saveBaseName,
                        opened.title,
                        opened.gameKey,
                        opened.displayName,
                    ),
                )
            }
            is RomResolution.Disc -> {
                onPrepared()
                startActivity(
                    GameActivity.discIntent(
                        this@MainActivity,
                        resolution,
                        opened.saveBaseName,
                        opened.title,
                        opened.gameKey,
                        opened.displayName,
                    ),
                )
            }
            is RomResolution.Failure -> message = failureMessage(resolution)
        }
    }

    /** Stops a prepared game whose core cannot run here or whose bundled files cannot be put in place. */
    private fun gateCore(opened: Opened): Opened {
        val resolution = withChosenCore(opened.resolution)
        val core: Core
        val system: String
        if (resolution is RomResolution.Prepared) {
            core = resolution.core
            system = resolution.system
        } else if (resolution is RomResolution.Disc) {
            core = resolution.core
            system = resolution.system
        } else {
            return opened
        }
        val gate =
            checkCore(core, supportsGles3(this)) { bundled ->
                prepareAssets(bundled, systemDirectory(filesDir), { assets.open(bundled.archive) })
            }
        val failure = coreFailure(gate, opened.displayName, system)
        if (failure == null) {
            return Opened(opened.displayName, opened.title, opened.saveBaseName, resolution, opened.gameKey)
        }
        return Opened(opened.displayName, opened.title, opened.saveBaseName, failure, opened.gameKey)
    }

    /** [resolution] for the core the player chose for its console, which the game and the gate then use. */
    private fun withChosenCore(resolution: RomResolution): RomResolution {
        val system = systemOf(resolution)
        if (system == null) {
            return resolution
        }
        val chosen = Settings(this).chosenCore(system)
        if (chosen == null) {
            return resolution
        }
        return resolution.withCore(chosen)
    }

    private fun coreFailure(
        gate: CoreGate,
        fileName: String,
        system: String,
    ): RomResolution.Failure? =
        when (gate) {
            CoreGate.Go -> null
            CoreGate.NeedsGles3 -> RomResolution.Failure.NeedsGles3(fileName, system)
            is CoreGate.AssetsFailed -> RomResolution.Failure.CoreFilesFailed(fileName, system, gate.reason)
        }

    private fun prepareGame(game: Game): Opened? {
        val found = gameFileOf(game)
        if (found == null) {
            return null
        }
        val (tree, file) = found
        val biosFailure = discBiosFailure(game)
        val disc = discOf(game, tree)
        val resolution =
            if (biosFailure != null) {
                biosFailure
            } else if (disc != null) {
                disc
            } else if (game.system == ARCADE_SYSTEM) {
                prepareArcadeGame(game, tree, file)
            } else {
                prepareRom(
                    game.fileName,
                    { tree.open(file.id) },
                    File(cacheDir, "rom"),
                    game.system,
                    game.crc,
                ) { Log.w(LOG_TAG, "Cannot read ROM ${game.fileName}", it) }
            }
        return Opened(game.fileName, game.title, game.saveBaseName(), resolution, game.key.text)
    }

    // A disc is too big to copy at each launch: the game process reads its files from their documents (null for a cartridge or a zipped disc).
    private fun discOf(
        game: Game,
        tree: ReadTree,
    ): RomResolution? {
        if (!readsInPlace(game.system, game.fileName)) {
            return null
        }
        val treeUri = romFolderUriOf(game)
        if (treeUri == null) {
            return null
        }
        val siblings =
            try {
                siblingsOf(tree, game.path)
            } catch (e: IOException) {
                Log.w(LOG_TAG, "Cannot list the folder of ${game.path}", e)
                return RomResolution.Failure.Unreadable(game.fileName)
            }
        val nodes = siblings.filter { !it.isFolder && !isIgnoredName(it.name) }.associateBy { it.name }
        val indexedReferences = app.indexedReferences(game)
        val resolution =
            try {
                discLaunch(
                    game.system,
                    game.fileName,
                    nodes.keys.toList(),
                    indexedReferences,
                    { sheetReferencesOf(tree, nodes.getValue(it)) },
                    { name, failure -> Log.w(LOG_TAG, "Skipped the unreadable disc list $name", failure) },
                ) { name ->
                    nodes[name]?.let {
                        DocumentsContract
                            .buildDocumentUriUsingTree(
                                Uri.parse(treeUri),
                                it.id,
                            ).toString()
                    }
                }
            } catch (e: IOException) {
                Log.w(LOG_TAG, "Cannot read the disc sheets of ${game.path}", e)
                return RomResolution.Failure.Unreadable(game.fileName)
            }
        if (resolution is RomResolution.Disc) {
            return withGeneratedM3u(resolution, game.fileName)
        }
        return resolution
    }

    private fun sheetReferencesOf(
        tree: ReadTree,
        sheet: TreeNode,
    ): List<String> =
        tree.open(sheet.id).use {
            sheetReferences(sheet.name, String(readSheetBytes(it, sheet.name), Charsets.UTF_8))
        }

    // The generated .m3u is a file of the cache, sent to the core like any disc file.
    private fun withGeneratedM3u(
        disc: RomResolution.Disc,
        fileName: String,
    ): RomResolution {
        val m3u = disc.generatedM3u
        if (m3u == null) {
            return disc
        }
        val file = File(File(cacheDir, "disc").apply { mkdirs() }, "generated.m3u")
        try {
            file.writeText(m3u.text)
        } catch (e: IOException) {
            Log.w(LOG_TAG, "Cannot write the disc list of $fileName", e)
            return RomResolution.Failure.Unreadable(fileName)
        }
        val listing = DiscFile(m3u.virtualPath, Uri.fromFile(file).toString())
        return disc.copy(files = listOf(listing) + disc.files, generatedM3u = null)
    }

    // Usable is judged on the copies the core will read; the BIOS check only tells a wrong version from a missing file.
    private fun discBiosFailure(game: Game): RomResolution.Failure? {
        val needed = discBiosFor(game.system, game.fileName)
        if (needed.isEmpty()) {
            return null
        }
        val usable = usableBios(BIOS_CATALOG, systemDirectory(filesDir))
        val wrong =
            app.bios.state.value.lines
                .filter { it.status is BiosStatus.WrongVersion }
                .map { it.entry.fileName }
                .toSet()
        return when (val gate = checkDiscBios(needed, usable, wrong)) {
            is BiosGate.Go -> null
            is BiosGate.Missing -> RomResolution.Failure.MissingBios(game.fileName, gate.fileNames)
            is BiosGate.WrongVersion -> RomResolution.Failure.WrongVersionBios(game.fileName, gate.fileNames)
        }
    }

    // The BIOS files are copied to the system directory the core reads, so its content is what the game will see.
    private fun prepareArcadeGame(
        game: Game,
        tree: ReadTree,
        file: TreeNode,
    ): RomResolution {
        val siblings =
            try {
                siblingsOf(tree, game.path)
            } catch (e: IOException) {
                Log.w(LOG_TAG, "Cannot list the folder of ${game.path}", e)
                return RomResolution.Failure.Unreadable(game.fileName)
            }
        val biosPresent = File(systemDirectory(filesDir), NEOGEO_BIOS_FILE).isFile
        return prepareArcade(
            tree,
            file,
            siblings,
            app.arcadeList.game(game.crc),
            biosPresent,
            File(cacheDir, "rom"),
        ) { Log.w(LOG_TAG, "Cannot read ROM ${game.fileName}", it) }
    }

    // Leaving the screen (Back) while the ROM is being prepared cancels the launch.
    override fun onStop() {
        super.onStop()
        romOpening?.cancel()
        if (updates.state is UpdateState.Downloading && !isChangingConfigurations) {
            updates.cancelDownload()
        }
    }

    private fun prepare(
        uri: Uri,
        displayName: String,
    ): RomResolution =
        prepareRom(
            displayName,
            { contentResolver.openInputStream(uri) },
            File(cacheDir, "rom"),
            null,
            null,
        ) { Log.w(LOG_TAG, "Cannot read ROM $displayName", it) }

    private fun displayNameOf(uri: Uri): String {
        try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val name = cursor.getString(0)
                    if (name != null) {
                        return name
                    }
                }
            }
        } catch (e: SecurityException) {
            Log.w(LOG_TAG, "Cannot query display name of $uri", e)
        } catch (e: IllegalArgumentException) {
            Log.w(LOG_TAG, "Cannot query display name of $uri", e)
        }
        return uri.lastPathSegment.orEmpty()
    }

    private fun missingBiosMessage(failure: RomResolution.Failure.MissingBios): String {
        val names = namesText(failure.biosFileNames)
        if (failure.biosFileNames.size == 1) {
            return getString(R.string.error_missing_bios, failure.fileName, names)
        }
        return getString(R.string.error_missing_one_bios, failure.fileName, names)
    }

    private fun namesText(names: List<String>): String {
        if (names.size == 1) {
            return names.single()
        }
        val others = names.dropLast(1).joinToString(", ")
        return getString(R.string.error_names_or, others, names.last())
    }

    private fun failureMessage(failure: RomResolution.Failure): String =
        when (failure) {
            is RomResolution.Failure.Unsupported -> getString(R.string.error_unsupported, failure.fileName)
            is RomResolution.Failure.CorruptZip -> getString(R.string.error_corrupt_zip, failure.fileName)
            is RomResolution.Failure.Empty -> getString(R.string.error_empty, failure.fileName)
            is RomResolution.Failure.Unreadable -> getString(R.string.error_unreadable, failure.fileName)
            is RomResolution.Failure.MissingParent ->
                getString(R.string.error_missing_parent, failure.fileName, failure.parentFileName)
            is RomResolution.Failure.MissingDiscFile ->
                getString(R.string.error_missing_disc_file, failure.fileName, failure.missingFileName)
            is RomResolution.Failure.MissingBios -> missingBiosMessage(failure)
            is RomResolution.Failure.WrongVersionBios ->
                getString(R.string.error_wrong_bios, failure.fileName, namesText(failure.biosFileNames))
            is RomResolution.Failure.NeedsGles3 ->
                getString(R.string.error_needs_gles3, systemNameOf(failure.system))
            is RomResolution.Failure.CoreFilesFailed -> coreFilesMessage(failure)
        }

    private fun systemNameOf(system: String): String {
        val name = SYSTEM_NAMES[system]
        if (name == null) {
            return system
        }
        return getString(name)
    }

    private fun coreFilesMessage(failure: RomResolution.Failure.CoreFilesFailed): String {
        val system = systemNameOf(failure.system)
        return when (failure.reason) {
            AssetsFailure.NoSpace -> getString(R.string.error_core_files_no_space, system)
            AssetsFailure.Rejected -> getString(R.string.error_core_files_rejected, system)
            AssetsFailure.Io -> getString(R.string.error_core_files_io, system)
        }
    }

    private fun canInstall(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || packageManager.canRequestPackageInstalls()

    private fun openInstallSettings() {
        val target = Uri.parse("package:$packageName")
        startActivity(Intent(AndroidSettings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, target))
    }

    private fun openInstaller() {
        if (!canInstall()) {
            updates.send(UpdateEvent.InstallBlocked)
            return
        }
        // shortcut: Android 6 installer may reject content URIs, upgrade if a player on API 23 reports it
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", updates.apk)
        val intent =
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Log.w(LOG_TAG, "No installer for the update", e)
        }
        updates.send(UpdateEvent.InstallerOpened)
    }
}
