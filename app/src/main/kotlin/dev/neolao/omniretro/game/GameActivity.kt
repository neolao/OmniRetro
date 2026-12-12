package dev.neolao.omniretro.game

import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.hardware.input.InputManager
import android.net.Uri
import android.opengl.GLSurfaceView
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.PixelCopy
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.GLRetroViewData
import com.swordfish.libretrodroid.ShaderConfig
import dev.neolao.omniretro.R
import dev.neolao.omniretro.bios.systemDirectory
import dev.neolao.omniretro.display.DS_SYSTEM
import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.display.DsScreen
import dev.neolao.omniretro.display.DsView
import dev.neolao.omniretro.display.PictureRect
import dev.neolao.omniretro.display.SlotDp
import dev.neolao.omniretro.display.WonderSwanView
import dev.neolao.omniretro.display.dsOptionChanges
import dev.neolao.omniretro.display.other
import dev.neolao.omniretro.display.pictureAspect
import dev.neolao.omniretro.display.pictureLayout
import dev.neolao.omniretro.display.pictureSlot
import dev.neolao.omniretro.display.resolve
import dev.neolao.omniretro.display.shaderFor
import dev.neolao.omniretro.display.wonderSwanOptionChanges
import dev.neolao.omniretro.display.wonderSwanView
import dev.neolao.omniretro.folder.Folder
import dev.neolao.omniretro.gamepad.AnalogTriggers
import dev.neolao.omniretro.gamepad.PadMapping
import dev.neolao.omniretro.gamepad.Route
import dev.neolao.omniretro.gamepad.TRIGGER_AXES
import dev.neolao.omniretro.gamepad.keyCodeOf
import dev.neolao.omniretro.gamepad.readTriggers
import dev.neolao.omniretro.options.CoreOption
import dev.neolao.omniretro.options.DisplayOverrides
import dev.neolao.omniretro.options.GameOverrides
import dev.neolao.omniretro.options.changedValues
import dev.neolao.omniretro.options.listedOptions
import dev.neolao.omniretro.options.optionRows
import dev.neolao.omniretro.options.startOptionValues
import dev.neolao.omniretro.options.withOption
import dev.neolao.omniretro.rom.Core
import dev.neolao.omniretro.rom.GameSize
import dev.neolao.omniretro.rom.RomResolution
import dev.neolao.omniretro.rom.ScreenKind
import dev.neolao.omniretro.rom.gameSizeOf
import dev.neolao.omniretro.rom.screenOf
import dev.neolao.omniretro.save.DsvFind
import dev.neolao.omniretro.save.DsvWrite
import dev.neolao.omniretro.save.FolderChoice
import dev.neolao.omniretro.save.SaveOpening
import dev.neolao.omniretro.save.SaveRead
import dev.neolao.omniretro.save.backupsFolder
import dev.neolao.omniretro.save.convertDsv
import dev.neolao.omniretro.save.findDsv
import dev.neolao.omniretro.save.openSaveFolder
import dev.neolao.omniretro.save.saveFileName
import dev.neolao.omniretro.save.saveLock
import dev.neolao.omniretro.save.setAsideFolder
import dev.neolao.omniretro.settings.ConfigResult
import dev.neolao.omniretro.settings.ConfigStore
import dev.neolao.omniretro.settings.CoreOptionsStore
import dev.neolao.omniretro.settings.DsLastScreens
import dev.neolao.omniretro.settings.FastForwardSpeed
import dev.neolao.omniretro.settings.GameId
import dev.neolao.omniretro.settings.PadMappings
import dev.neolao.omniretro.settings.SaveEvent
import dev.neolao.omniretro.settings.SaveWrite
import dev.neolao.omniretro.settings.Settings
import dev.neolao.omniretro.settings.TouchProfiles
import dev.neolao.omniretro.settings.activeConfigStore
import dev.neolao.omniretro.settings.chooseSaveFolder
import dev.neolao.omniretro.settings.defaultPadMapping
import dev.neolao.omniretro.settings.isHdCapable
import dev.neolao.omniretro.settings.loadGameStart
import dev.neolao.omniretro.settings.saveRoot
import dev.neolao.omniretro.settings.settingsFile
import dev.neolao.omniretro.settings.tickMillis
import dev.neolao.omniretro.settings.writesOn
import dev.neolao.omniretro.state.ResumeDecision
import dev.neolao.omniretro.state.StateKind
import dev.neolao.omniretro.state.StateRead
import dev.neolao.omniretro.state.decideRestart
import dev.neolao.omniretro.state.decideResume
import dev.neolao.omniretro.touch.ActionChange
import dev.neolao.omniretro.touch.ContentSize
import dev.neolao.omniretro.touch.CustomLayout
import dev.neolao.omniretro.touch.InputDeviceInfo
import dev.neolao.omniretro.touch.PadButton
import dev.neolao.omniretro.touch.Rect
import dev.neolao.omniretro.touch.StylusAction
import dev.neolao.omniretro.touch.StylusEvent
import dev.neolao.omniretro.touch.StylusMotion
import dev.neolao.omniretro.touch.TouchAction
import dev.neolao.omniretro.touch.TouchLayout
import dev.neolao.omniretro.touch.TouchPlacement
import dev.neolao.omniretro.touch.TouchProfile
import dev.neolao.omniretro.touch.availableActions
import dev.neolao.omniretro.touch.hasGamepad
import dev.neolao.omniretro.touch.isGamepad
import dev.neolao.omniretro.touch.lowerScreenRect
import dev.neolao.omniretro.touch.newProfileName
import dev.neolao.omniretro.touch.padOf
import dev.neolao.omniretro.touch.playedLayout
import dev.neolao.omniretro.touch.playedPlacement
import dev.neolao.omniretro.touch.profileOptions
import dev.neolao.omniretro.touch.splitScreen
import dev.neolao.omniretro.touch.touchArea
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.EdgeToEdgeBars
import dev.neolao.omniretro.ui.OmniRetroTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.math.max
import kotlin.math.min
import dev.neolao.omniretro.display.coreOptions as dsCoreOptions
import dev.neolao.omniretro.display.gameSize as dsGameSize

private const val LOG_TAG = "OmniRetro"

/** Pause screenshots are taken at most this wide: they are kept in every state file. */
private const val SCREENSHOT_MAX_WIDTH = 480

/** How long the paused picture waits for its new layout, then for the frame drawn with it. */
private const val REDRAW_TIMEOUT_MS = 2_000L

private const val SURFACE_POLL_MS = 10L

// The first seconds of play, in which a game may erase the save it was given.
private const val WIPE_WINDOW_MS = 10_000L
private const val WIPE_CHECK_INTERVAL_MS = 2_000L

// The indicator chip over the picture: the scrim colour, lighter than the menu's.
private const val CHIP_SCRIM_ALPHA = 0.7f

/** What a folder pick is for, remembered while the picker is on screen (it pauses the activity). */
private enum class PickPurpose {
    /** The game has not started: the folder is where its save is read from. */
    Start,

    /** The game is running and its save cannot be written: the session moves to the folder. */
    MoveSession,
}

class GameActivity : ComponentActivity() {
    private var shownState by mutableStateOf<GameState>(GameState.Loading)

    /** Every way out of Running goes through this setter, which lets go of the pad. */
    private var state: GameState
        get() = shownState
        set(next) {
            val view = retroView
            if (view != null && releasesPad(shownState, next)) {
                releaseGamepad(view)
            }
            shownState = next
        }
    private val launchId = UUID.randomUUID().toString()
    private var retroView by mutableStateOf<GLRetroView?>(null)
    private var saves: GameSaves? = null
    private var saveWrite = SaveWrite.LEAVING
    private var saveTicker: Job? = null
    private var states: GameStates? = null
    private var statesAvailable by mutableStateOf(false)
    private var quickRead by mutableStateOf<StateRead?>(null)
    private var pauseError by mutableStateOf<String?>(null)
    private var screenshot: Deferred<ByteArray>? = null
    private var stateBusy = false
    private var display by mutableStateOf(DisplaySettings.DEFAULT)
    private var systemDisplay by mutableStateOf(DisplaySettings.DEFAULT)
    private var overrides by mutableStateOf(GameOverrides.NONE)
    private var optionCatalog by mutableStateOf<List<CoreOption>>(emptyList())
    private var systemOptionValues by mutableStateOf<Map<String, String>>(emptyMap())
    private var appliedPicture by mutableStateOf<AppliedPicture?>(null)
    private val hdCapable by lazy { isHdCapable(this) }
    private var closing = false
    private lateinit var gameName: String
    private lateinit var saveName: String
    private lateinit var system: String
    private lateinit var gameKey: String
    private var configStore: ConfigStore? = null
    private var configReached by mutableStateOf(true)
    private val coreOptions by lazy { CoreOptionsStore(settingsFile(applicationContext)) }
    private val profiles by lazy { TouchProfiles(settingsFile(applicationContext)) }
    private var pendingPick: PickPurpose? = null

    /** The player answered the DeSmuME save offer of this game: it is not made again in this session. */
    private var dsvAnswered = false
    private var folderMessage by mutableStateOf<String?>(null)
    private val folderPicker =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { onFolderPicked(it) }
    private var gamepadPresent by mutableStateOf(false)
    private var vibrateOnTouch by mutableStateOf(true)
    private var touchLayoutVersion by mutableStateOf(0)
    private var areaLandscape = false
    private var shownDsScreen by mutableStateOf(DsScreen.TOP)
    private var appliedDsView: DsView? = null
    private var appliedWonderSwan: WonderSwanView? = null
    private var orientationBeforeEdit = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    private var fastForward by mutableStateOf(FastForward(FastForwardSpeed.X2))
    private val analogTriggers = AnalogTriggers()
    private val pressedKeys = PressedKeys()
    private val dsLastScreens by lazy { DsLastScreens(settingsFile(applicationContext)) }
    private var stylusDownTime: Long? = null
    private val stylusMotion = StylusMotion()
    private var rewind by mutableStateOf<RewindDriver?>(null)

    // Read when the screen resumes: the input handlers run for every gamepad event.
    private var padRouting = PadRouting(PadMapping(emptyMap()), emptyMap())
    private val inputDeviceListener =
        object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) = refreshGamepadPresence()

            override fun onInputDeviceRemoved(deviceId: Int) = refreshGamepadPresence()

            override fun onInputDeviceChanged(deviceId: Int) = refreshGamepadPresence()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        liveScreens.incrementAndGet()
        val name = intent.getStringExtra(EXTRA_GAME_NAME)
        if (name == null) {
            state = GameState.Error
            gameName = ""
        } else {
            gameName = name
        }
        saveName = saveFileName(gameName)
        hideSystemBars()
        setContent {
            OmniRetroTheme(dark = true) {
                EdgeToEdgeBars(dark = true)
                GameScreen()
            }
        }
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (state == GameState.Running) {
                        openPause()
                        return
                    }
                    if (state is GameState.SaveRejected) {
                        finish()
                        return
                    }
                    closing = true
                    saveThen { finish() }
                }
            },
        )
        system = intent.getStringExtra(EXTRA_SYSTEM).orEmpty()
        gameKey = launchKey(intent.getStringExtra(EXTRA_GAME_KEY), intent.getStringExtra(EXTRA_ROM_PATH).orEmpty())
        if (system == DS_SYSTEM) {
            shownDsScreen = dsLastScreens.get(gameKey)
        }
        requestedOrientation = Settings(this).gameOrientation.requested
        val aside = openAppFolder("set-aside") { setAsideFolder(filesDir, system) }
        val backups = openAppFolder("backups") { backupsFolder(filesDir, system, create = true) }
        val core = coreOfIntent()
        if (name != null && aside != null && backups != null && core != null) {
            saves = GameSaves(saveName, aside, backups)
            states = GameStates(gameName, core.id)
            loadSaveThenStart()
        } else {
            state = GameState.Error
        }
    }

    /** The app-private folder [label] of this system (set-aside bytes, save backups) given by [open], or null when it cannot be opened. */
    private fun openAppFolder(
        label: String,
        open: () -> Folder?,
    ): Folder? {
        if (system.isEmpty()) {
            return null
        }
        try {
            return open()
        } catch (e: IOException) {
            Log.w(LOG_TAG, "Cannot open the $label folder of $system", e)
            return null
        }
    }

    /** Resolves the save root and reads the game's save from it. Blocking: off the main thread, under the save lock. */
    private fun openSaves(): SaveOpening {
        val opening = openSaveFolder(saveRoot(this), system, saveName)
        val cause =
            when (opening) {
                is SaveOpening.Unreachable -> opening.cause
                is SaveOpening.Failed -> opening.cause
                is SaveOpening.Ready -> null
            }
        if (cause != null) {
            Log.w(LOG_TAG, "Cannot open the save folder of $system", cause)
        }
        return opening
    }

    private fun loadSaveThenStart() {
        lifecycleScope.launch {
            loadConfig()
            openThenStart()
        }
    }

    private suspend fun openThenStart() {
        val (opening, dsvFind) = withContext(Dispatchers.IO) { saveLock.withLock { openWithDsv() } }
        when (opening) {
            is SaveOpening.Ready -> offerDsvOrStart(opening, dsvFind)
            is SaveOpening.Unreachable -> state = GameState.FolderUnavailable
            else -> state = GameState.Error
        }
    }

    /** The save folder opened, with what it offers of a DeSmuME save read at the same moment. Blocking, under the save lock. */
    private fun openWithDsv(): Pair<SaveOpening, DsvFind> {
        val opening = openSaves()
        if (opening !is SaveOpening.Ready) {
            return opening to DsvFind.None
        }
        return opening to findDsvIfNoSave(opening)
    }

    /** The DeSmuME save of a DS game that has no save, until the player answered the offer. Blocking, under the save lock. */
    private fun findDsvIfNoSave(opening: SaveOpening.Ready): DsvFind {
        if (dsvAnswered || !looksForDsv(system, opening.read)) {
            return DsvFind.None
        }
        return findDsv(opening.saves, gameName)
    }

    private fun offerDsvOrStart(
        opening: SaveOpening.Ready,
        dsvFind: DsvFind,
    ) {
        when (dsvFind) {
            DsvFind.None -> startFrom(opening)
            is DsvFind.Offer -> state = GameState.ConvertDsv(opening.saves, dsvFind.raw)
            is DsvFind.Rejected -> {
                Log.w(LOG_TAG, "DeSmuME save not recognized (no footer or sizes not matching): ${dsvFind.name}")
                toastLong(R.string.dsv_ignored)
                startFrom(opening)
            }
            is DsvFind.Unreadable -> {
                Log.w(LOG_TAG, "Cannot read the DeSmuME save of $gameName", dsvFind.cause)
                toastLong(R.string.dsv_unreadable)
                startFrom(opening)
            }
        }
    }

    /** Writes the converted save; every way out reads the folder again so the game starts from what is really there. */
    private fun convertDsvThenStart(choice: GameState.ConvertDsv) {
        dsvAnswered = true
        state = GameState.Loading
        lifecycleScope.launch {
            val write =
                withContext(Dispatchers.IO) { saveLock.withLock { convertDsv(choice.saves, gameName, choice.raw) } }
            if (write is DsvWrite.Failed) {
                Log.w(LOG_TAG, "Cannot write the converted save of $gameName", write.cause)
                toastLong(R.string.dsv_convert_failed)
            }
            openThenStart()
        }
    }

    private fun startWithoutDsv() {
        dsvAnswered = true
        state = GameState.Loading
        lifecycleScope.launch { openThenStart() }
    }

    /** The id of this game for the config stores: the library key locally, the ROM file name in the config folder. */
    private fun configGame(): GameId {
        val romName =
            configRomName(intent.getStringExtra(EXTRA_ROM_NAME), intent.getStringExtra(EXTRA_ROM_PATH).orEmpty())
        return GameId(system, gameKey, romName, gameName, coreOfIntent()?.id.orEmpty())
    }

    /** Reads the settings of the system and the game fresh from the active store; the defaults when it cannot be reached. */
    private suspend fun loadConfig() {
        val store = activeConfigStore(applicationContext)
        configStore = store
        val start = loadGameStart(store, configGame())
        systemOptionValues = start.values
        systemDisplay = start.systemDisplay
        overrides = start.overrides
        display = overrides.display.over(systemDisplay)
        configReached = start.reached
        if (!start.reached) {
            toastLong(R.string.config_unreachable_game)
        }
    }

    /** Writes through the active store; nothing is written anywhere when it was not reached, and a failure says so. */
    private suspend fun saveConfig(write: suspend (ConfigStore) -> ConfigResult<Unit>) {
        val store = configStore
        if (store == null || !configReached) {
            return
        }
        val result = write(store)
        if (result is ConfigResult.Unreachable) {
            configReached = false
            toastLong(R.string.config_unreachable_game)
        }
    }

    private fun startFrom(opening: SaveOpening.Ready) {
        val current = saves
        val read = opening.read
        if (current == null) {
            state = GameState.Error
            return
        }
        if (read is SaveRead.Unreadable) {
            Log.w(LOG_TAG, "Cannot read save $saveName", read.cause)
            state = GameState.SaveUnreadable
            return
        }
        val loaded = loadedBytes(read)
        current.start(opening.saves, loaded)
        states?.start(opening.saves, loaded)
        lifecycleScope.launch { resumeOrStart(opening, loaded) }
    }

    private suspend fun resumeOrStart(
        opening: SaveOpening.Ready,
        loaded: ByteArray?,
    ) {
        val autosave = states?.read(StateKind.Auto) ?: StateRead.Missing
        val decision =
            if (intent.getBooleanExtra(EXTRA_FROM_AUTOSAVE, false)) {
                decideRestart(autosave, opening.read)
            } else {
                decideResume(Settings(this).resumeWhereLeft, autosave, opening.read)
            }
        when (decision) {
            ResumeDecision.StartFromSave -> startGame(loaded)
            is ResumeDecision.Resume -> startGame(loaded, decision.file.state)
            ResumeDecision.AutosaveUnreadable -> {
                toast(R.string.resume_failed)
                startGame(loaded)
            }
            is ResumeDecision.Choose -> {
                val modified = saveModified(opening)
                state = GameState.ChooseProgress(decision.file, modified, loaded)
            }
            ResumeDecision.SaveUnreadable -> state = GameState.SaveUnreadable
        }
    }

    /** When the save file was last written, or null when the folder does not tell. */
    private suspend fun saveModified(opening: SaveOpening.Ready): Long? =
        withContext(Dispatchers.IO) {
            saveLock.withLock {
                try {
                    opening.saves.find(saveName)?.modified
                } catch (e: IOException) {
                    Log.w(LOG_TAG, "Cannot date save $saveName", e)
                    null
                }
            }
        }

    private fun toast(message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun toastLong(message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun loadedBytes(read: SaveRead): ByteArray? {
        if (read is SaveRead.Loaded) {
            return read.bytes
        }
        return null
    }

    private fun pickFolder(purpose: PickPurpose) {
        pendingPick = purpose
        folderPicker.launch(null)
    }

    /** After the picker: the folder is probed and adopted, then the save is read from it. */
    private fun onFolderPicked(tree: Uri?) {
        val purpose = pendingPick
        pendingPick = null
        if (tree == null || purpose == null) {
            return
        }
        folderMessage = null
        lifecycleScope.launch {
            val (opening, dsvFind) = withContext(Dispatchers.IO) { saveLock.withLock { choosePicked(tree, purpose) } }
            if (opening == null) {
                folderMessage = getString(R.string.folder_refused)
            } else if (opening is SaveOpening.Ready) {
                useNewFolder(purpose, opening, dsvFind)
            } else {
                folderMessage = getString(R.string.folder_not_usable)
            }
        }
    }

    /** The picked folder opened (null when refused) and, for a start, its DeSmuME save read at the same moment. */
    private fun choosePicked(
        tree: Uri,
        purpose: PickPurpose,
    ): Pair<SaveOpening?, DsvFind> {
        val opening = chooseThenOpen(tree)
        if (purpose != PickPurpose.Start || opening !is SaveOpening.Ready) {
            return opening to DsvFind.None
        }
        return opening to findDsvIfNoSave(opening)
    }

    /** Null when the picked folder failed the write probe. */
    private fun chooseThenOpen(tree: Uri): SaveOpening? {
        if (chooseSaveFolder(this, tree) == FolderChoice.Refused) {
            return null
        }
        return openSaves()
    }

    private fun useNewFolder(
        purpose: PickPurpose,
        opening: SaveOpening.Ready,
        dsvFind: DsvFind,
    ) {
        when (purpose) {
            PickPurpose.Start -> offerDsvOrStart(opening, dsvFind)
            PickPurpose.MoveSession -> moveSessionTo(opening)
        }
    }

    private fun moveSessionTo(opening: SaveOpening.Ready) {
        val read = opening.read
        if (read is SaveRead.Unreadable) {
            Log.w(LOG_TAG, "Cannot read save $saveName", read.cause)
            folderMessage = getString(R.string.folder_not_usable)
            return
        }
        if (saves?.moveTo(opening.saves) != true) {
            folderMessage = getString(R.string.folder_not_usable)
            return
        }
        states?.moveTo(opening.saves)
        saveThen { if (closing) finish() }
    }

    /** [resume] is the autosave to go back to once the game rendered its first frame. */
    private fun startGame(
        saveRam: ByteArray?,
        resume: ByteArray? = null,
    ) {
        state = GameState.Loading
        retroView = buildRetroView(saveRam, resume)
        updateRewind(Settings(this))
    }

    /**
     * Writes the save RAM off the main thread; on failure shows the retry screen, on the first conflict
     * of the session the conflict screen, else runs [onSaved]. The autosave goes right after a written save,
     * with the save RAM it took; its failure is only logged, and toasted when the screen is closing.
     * A [periodic] write leaves the rewind and the autosave alone.
     */
    private fun saveThen(
        periodic: Boolean = false,
        onSaved: () -> Unit,
    ) {
        lifecycleScope.launch {
            if (!periodic) {
                rewind?.stopAndJoin()
            }
            val result = writeSaveRam()
            val outcome = result.outcome
            if (outcome is SaveOutcome.ShowWriteFailed) {
                Log.w(LOG_TAG, "Cannot write save $saveName", outcome.cause)
                state = GameState.SaveWriteFailed
                return@launch
            }
            if (outcome is SaveOutcome.ShowWiped) {
                val view = retroView
                if (view != null) {
                    rejectSave(
                        view,
                        GameState.SaveRejected(wiped = true, fileSize = outcome.fileSize, coreSize = outcome.coreSize),
                    )
                }
                return@launch
            }
            if (periodic) {
                reportPeriodic(outcome)
                onSaved()
                return@launch
            }
            val autosaved = autosave(result.saveRam)
            if (state == GameState.SaveWriteFailed) {
                runAgain()
            }
            if (autosaved is StateSaving.Failed) {
                Log.w(LOG_TAG, "Cannot write the autosave of $gameName", autosaved.cause)
                if (closing) {
                    toast(R.string.pause_autosave_failed)
                }
            }
            if (outcome == SaveOutcome.ShowConflict) {
                state = GameState.SaveConflict
                return@launch
            }
            if (outcome == SaveOutcome.ShowBackupFailed) {
                state = GameState.SaveBackupFailed
                return@launch
            }
            onSaved()
        }
    }

    private suspend fun writeSaveRam(): SaveResult {
        val view = retroView
        val current = saves
        if (view == null || current == null) {
            return SaveResult(SaveOutcome.Saved, null)
        }
        return current.save { view.serializeSRAM() }
    }

    /** [saveRam]: what the save just took (null: none), recorded with the auto state. */
    private suspend fun autosave(saveRam: ByteArray?): StateSaving {
        val view = retroView
        val current = states
        val currentSaves = saves
        if (view == null || current == null || currentSaves == null) {
            return StateSaving.Skipped
        }
        val enabled = currentSaves.started && Settings(this).resumeWhereLeft
        return current.autosave(enabled, saveRam) { view.serializeState() }
    }

    // The save is taken before the view goes away: LibretroDroid only stops its emulation thread on destroy.
    // A finishing screen was already saved by Quit or Back on a problem screen, or the user chose to quit without saving.
    override fun onPause() {
        saveTicker?.cancel()
        saveTicker = null
        rewind?.stop()
        if (!isFinishing) {
            // Leaving the screen drops a pending close: a later Retry only saves. Picking a folder is not leaving.
            if (pendingPick == null) {
                closing = false
            }
            if (writesOn(saveWrite, SaveEvent.LEAVE)) {
                saveThen { }
            }
        }
        getSystemService(InputManager::class.java).unregisterInputDeviceListener(inputDeviceListener)
        super.onPause()
    }

    override fun onStart() {
        super.onStart()
        if (retroView != null) {
            markRunning()
        }
    }

    // Android killing a game that is out of sight must not look like a crash: the marker goes once the save was tried.
    override fun onStop() {
        super.onStop()
        rewind?.stop()
        if (!isFinishing) {
            if (writesOn(saveWrite, SaveEvent.LEAVE)) {
                saveThen { }
            }
            clearOwnCrashMarker(filesDir, launchId)
        }
    }

    // Each game gets a fresh process: no core state or cache from the previous one.
    override fun onDestroy() {
        super.onDestroy()
        rewind?.close()
        val remaining = liveScreens.decrementAndGet()
        if (isFinishing) {
            clearOwnCrashMarker(filesDir, launchId)
        }
        if (shouldKillGameProcess(remaining, isFinishing)) {
            Process.killProcess(Process.myPid())
        }
    }

    // Crash recovery is best effort: a marker that cannot be written must not stop the game.
    private fun markRunning() {
        try {
            writeCrashMarker(filesDir, crashMarker())
        } catch (failure: IOException) {
            Log.w(LOG_TAG, "Cannot write the crash marker of $gameName", failure)
        }
    }

    private fun crashMarker() =
        CrashMarker(
            system,
            intent.getStringExtra(EXTRA_CORE).orEmpty(),
            intent.getStringExtra(EXTRA_ROM_PATH).orEmpty(),
            gameName,
            launchId,
            Process.myPid(),
            intent.getStringExtra(EXTRA_GAME_KEY),
            intent.getStringExtra(EXTRA_ROM_NAME),
        )

    // Leaving for Home or opening the keyboard brings the bars back.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBars()
        }
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            // Before Android 11, the stable layout flag set by edge-to-edge keeps the hidden bars' room in the insets.
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                window.decorView.systemUiVisibility and View.SYSTEM_UI_FLAG_LAYOUT_STABLE.inv()
        }
    }

    override fun onResume() {
        super.onResume()
        val settings = Settings(this)
        vibrateOnTouch = settings.vibrateOnTouch
        saveWrite = settings.saveWrite
        startSaveTicker(tickMillis(settings.saveWrite, settings.saveInterval))
        applyPadRouting(settings)
        updateRewind(settings)
        getSystemService(InputManager::class.java).registerInputDeviceListener(inputDeviceListener, null)
        refreshGamepadPresence()
    }

    /** Writes the save every [millis] while the game runs; none when [millis] is null. A rewind in progress skips the tick. */
    private fun startSaveTicker(millis: Long?) {
        saveTicker?.cancel()
        saveTicker = null
        if (millis == null) {
            return
        }
        saveTicker =
            lifecycleScope.launch {
                while (true) {
                    delay(millis)
                    val rewinding = rewind?.rewinding == true
                    if (state == GameState.Running && !rewinding) {
                        saveThen(periodic = true) { }
                    }
                }
            }
    }

    private fun applyPadRouting(settings: Settings) {
        val default = defaultPadMapping(settings, system)
        padRouting = padRoutingOf(PadMappings(settingsFile(applicationContext)), system, default)
    }

    /** Rewind exists only while it is on, for the current view and window; off, nothing of it is left. */
    private fun updateRewind(settings: Settings) {
        val view = retroView
        val current = rewind
        val wanted = settings.rewindEnabled && rewinds(system) && view != null
        if (current != null &&
            (!wanted || current.view !== view || current.windowSeconds != settings.rewindWindow.seconds)
        ) {
            current.close()
            rewind = null
        }
        if (view == null || !wanted || rewind != null) {
            return
        }
        rewind =
            RewindDriver(
                scope = lifecycleScope,
                view = view,
                windowSeconds = settings.rewindWindow.seconds,
                isRunning = { state == GameState.Running },
                frameSpeed = { fastForward.frameSpeed },
                drawOneFrame = { drawOneFrame(view) },
                onSnapshotSize = { settings.rewindSnapshotBytes = it },
            )
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            rewind?.clear()
        }
    }

    private fun refreshGamepadPresence() {
        val inputManager = getSystemService(InputManager::class.java)
        val devices = inputManager.inputDeviceIds.toList().mapNotNull { inputManager.getInputDevice(it) }
        gamepadPresent = hasGamepad(devices.map { InputDeviceInfo(it.sources, it.isVirtual) })
    }

    private fun coreOfIntent(): Core? = intent.getStringExtra(EXTRA_CORE)?.let { Core.valueOf(it) }

    private fun buildRetroView(
        saveRam: ByteArray?,
        resume: ByteArray?,
    ): GLRetroView? {
        val romPath = intent.getStringExtra(EXTRA_ROM_PATH)
        val core = coreOfIntent()
        if (romPath == null || core == null) {
            state = GameState.Error
            return null
        }
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            markRunning()
        }
        val data = GLRetroViewData(this)
        data.coreFilePath = File(applicationInfo.nativeLibraryDir, core.libraryFileName).absolutePath
        data.gameFilePath = romPath
        data.systemDirectory = systemDirectory(filesDir).apply { mkdirs() }.absolutePath
        data.saveRAMState = saveRam
        data.shader = currentShaderConfig()
        val catalog = coreOptions.catalog(core.id)
        areaLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val startView = dsView(areaLandscape)
        appliedDsView = startView
        val startWonderSwan = wonderSwan()
        appliedWonderSwan = startWonderSwan
        val appValues = appOptions(startView, startWonderSwan)
        data.variables = startVariables(startOptionValues(catalog, system, systemOptionValues, overrides, appValues))
        data.savesDirectory = File(filesDir, "core-saves").apply { mkdirs() }.absolutePath
        val view = GLRetroView(this, data)
        lifecycle.addObserver(view)
        lifecycleScope.launch {
            view.getGLRetroErrors().first()
            state = GameState.Error
            rewind?.stop()
        }
        lifecycleScope.launch {
            view.getGLRetroEvents().first { it is GLRetroView.GLRetroEvents.FrameRendered }
            rememberDeclaredOptions(view, core.id)
            chooseController(view)
            val refused = saveRam != null && coreRefusedSave(view, saveRam)
            if (resume != null && !unserialize(view, resume)) {
                toast(R.string.resume_failed)
            }
            saves?.markStarted()
            if (state == GameState.Loading) {
                state = GameState.Running
            }
            applyFastForward()
            if (saveRam != null && !refused) {
                watchForWipe(view, saveRam)
            }
        }
        return view
    }

    /**
     * Plays port 0 with the controller [controllerIdOf] picks for the system, when the core offers it.
     * Must run before a state is restored (ADR 021).
     */
    private fun chooseController(view: GLRetroView) {
        val ports = view.getControllers()
        if (ports.isEmpty()) {
            return
        }
        val offered = ports[0].mapNotNull { controller -> controller.description?.let { controller.id to it } }
        val id = controllerIdOf(system, offered)
        if (id != null) {
            view.setControllerType(0, id)
        }
    }

    /** Stores the options the core declares, so the settings can list them; a core that declares none keeps the last list. */
    private suspend fun rememberDeclaredOptions(
        view: GLRetroView,
        coreId: String,
    ) {
        val declared = declaredOptions(view)
        if (declared.isEmpty()) {
            return
        }
        withContext(Dispatchers.IO) { coreOptions.saveCatalog(coreId, declared) }
    }

    /** Rejects the save and returns true when the core did not keep [loaded]; a core that does not answer is no verdict. */
    private suspend fun coreRefusedSave(
        view: GLRetroView,
        loaded: ByteArray,
    ): Boolean {
        val core = saveRamNow(view)
        if (core == null || coreKeptSave(loaded, core)) {
            return false
        }
        rejectSave(view, GameState.SaveRejected(wiped = false, fileSize = loaded.size, coreSize = core.size))
        return true
    }

    /**
     * During the first seconds of play (time spent running and resumed), saves refuse blank bytes and the
     * sampler shows the rejection promptly when the game erased the save it was given.
     */
    private suspend fun watchForWipe(
        view: GLRetroView,
        loaded: ByteArray,
    ) {
        val current = saves
        if (current == null) {
            return
        }
        current.openWipeWindow()
        var played = 0L
        while (played < WIPE_WINDOW_MS) {
            delay(WIPE_CHECK_INTERVAL_MS)
            if (state != GameState.Running || !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                continue
            }
            played += WIPE_CHECK_INTERVAL_MS
            val core = saveRamNow(view)
            if (core != null && gameErased(loaded, core)) {
                rejectSave(view, GameState.SaveRejected(wiped = true, fileSize = loaded.size, coreSize = core.size))
                return
            }
        }
        current.closeWipeWindow()
    }

    /** A conflict or a backup failure met by a periodic write is shown once, like any other write; the game waits. */
    private fun reportPeriodic(outcome: SaveOutcome) {
        val shown: GameState
        if (outcome == SaveOutcome.ShowConflict) {
            shown = GameState.SaveConflict
        } else if (outcome == SaveOutcome.ShowBackupFailed) {
            shown = GameState.SaveBackupFailed
        } else {
            return
        }
        // Paused meanwhile: the report replaces the pause panel; any other screen is a problem shown first.
        if (state != GameState.Running && state != GameState.Paused) {
            return
        }
        val view = retroView
        if (view != null) {
            view.renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
            view.audioEnabled = false
        }
        state = shown
    }

    private fun rejectSave(
        view: GLRetroView,
        rejected: GameState.SaveRejected,
    ) {
        saves?.keepOriginal()
        rewind?.stop()
        view.renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
        view.audioEnabled = false
        state = rejected
    }

    @Composable
    private fun GameScreen() {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            val view = retroView
            val gestureInsets = rememberGestureInsets()
            val content = ContentSize(maxWidth.value, maxHeight.value)
            val landscape = content.width > content.height
            SideEffect { areaLandscape = landscape }
            val ds = dsView(landscape)
            val held = wonderSwan()
            val padId = padIdOf(held)
            val size = gameSize(landscape)
            // A DS and a vertical WonderSwan keep their picture clear of the controls below it in portrait; in landscape they are drawn over the picture.
            val touchLayout =
                TouchLayout(
                    pictureAspect(display.aspect, size),
                    keepClear =
                        ds != null || held?.keepClear == true,
                )
            // A system with no known pad has no touch controls: an empty pad draws and hits nothing.
            val pad = remember(padId) { padOf(padId).orEmpty() }
            val defaultPlacement =
                remember(content, gestureInsets, touchLayout, pad) {
                    splitScreen(content, gestureInsets, touchLayout, pad)
                }
            val area = touchArea(content, gestureInsets)
            // The profile follows the orientation: turning the phone switches to the one resolved for it.
            val profile =
                remember(defaultPlacement, touchLayoutVersion) {
                    profiles.resolve(padId, gameKey, defaultPlacement.landscape)
                }
            val saved = profile.layout
            val opacity = remember(profile) { profile.opacityOr(Settings(this@GameActivity).touchOpacity) }
            val placement = remember(defaultPlacement, saved) { playedPlacement(defaultPlacement, saved, area) }
            val touch = !gamepadPresent
            val slot =
                pictureSlot(
                    touch,
                    placement.picture.asSlot(),
                    content.width,
                    content.height,
                    placement.landscape,
                    display,
                )
            val layout = pictureLayout(slot, LocalDensity.current.density, placement.landscape, size, display)
            if (view != null && state != GameState.Error) {
                AndroidView(factory = { view }, modifier = pictureModifier(layout.rect))
                val started = state == GameState.Running || state == GameState.Paused
                LaunchedEffect(view, ds, started) {
                    if (started) {
                        pushDsView(view, ds)
                    }
                }
                LaunchedEffect(view, held, started) {
                    if (started) {
                        pushWonderSwan(view, held)
                    }
                }
                LaunchedEffect(view, display, layout.buffer) {
                    view.holder.setFixedSize(layout.buffer.width, layout.buffer.height)
                    appliedPicture = AppliedPicture(display, size, layout.buffer)
                }
            }
            val picture = layout.rect
            var lowerScreen: Rect? = null
            if (ds != null) {
                lowerScreen = lowerScreenRect(picture.inDp(LocalDensity.current.density), ds)
            }
            val onStylus = { event: StylusEvent -> sendStylus(view, picture, event) }
            if (touch && (state == GameState.Loading || state == GameState.Running)) {
                val sink = if (view != null) libretroSink(view) else noSink
                TouchControls(
                    placement,
                    padId,
                    sink,
                    ::onTouchActions,
                    vibrateOnTouch,
                    opacity,
                    lowerScreen,
                    onStylus,
                )
            } else if (ds != null && state == GameState.Running) {
                StylusPad(lowerScreen, onStylus)
            }
            if (rewind?.rewinding == true) {
                Chip(stringResource(R.string.rewind_indicator), Modifier.align(Alignment.TopEnd))
            } else if (fastForward.on && state == GameState.Running) {
                Chip(
                    stringResource(R.string.fast_forward_indicator, fastForward.speed.factor),
                    Modifier.align(Alignment.TopEnd),
                )
            }
            val s = state
            when (s) {
                GameState.Loading -> Text(stringResource(R.string.game_loading), Modifier.align(Alignment.Center))
                GameState.Running -> Unit
                GameState.Paused ->
                    PausePanel(
                        pauseActions(
                            touchEditSetup(
                                padId,
                                defaultPlacement,
                                playedLayout(defaultPlacement, saved, area),
                                profile.id,
                                opacity,
                                area,
                            ),
                            profileActions(padId, profile, defaultPlacement.landscape, touch),
                        ),
                    )
                is GameState.ChooseProgress -> ChooseProgressScreen(s)
                is GameState.ConvertDsv ->
                    SaveProblemScreen(
                        message = stringResource(R.string.dsv_convert_title, gameName),
                        actions =
                            listOf(
                                stringResource(R.string.dsv_convert_yes) to { convertDsvThenStart(s) },
                                stringResource(R.string.dsv_convert_no) to { startWithoutDsv() },
                            ),
                    )
                GameState.Error -> ErrorScreen()
                GameState.SaveUnreadable ->
                    SaveProblemScreen(
                        message = stringResource(R.string.save_unreadable, gameName),
                        actions =
                            listOf(
                                stringResource(R.string.save_play_without_saving) to { playWithoutSaving() },
                                stringResource(R.string.game_back) to { finish() },
                            ),
                    )
                GameState.SaveWriteFailed -> SaveWriteFailedScreen()
                GameState.FolderUnavailable ->
                    SaveProblemScreen(
                        message = stringResource(R.string.save_folder_unavailable, gameName),
                        actions =
                            listOf(
                                stringResource(R.string.save_choose_folder) to { pickFolder(PickPurpose.Start) },
                                stringResource(R.string.save_play_without_saving) to { playWithoutSaving() },
                                stringResource(R.string.game_back) to { finish() },
                            ),
                    )
                is GameState.SaveRejected -> SaveRejectedScreen(s)
                GameState.SaveConflict ->
                    SaveProblemScreen(
                        message = stringResource(R.string.save_conflict, gameName),
                        actions = listOf(stringResource(R.string.ok) to { dismissConflict() }),
                    )
                GameState.SaveBackupFailed ->
                    SaveProblemScreen(
                        message = stringResource(R.string.save_backup_failed, gameName),
                        actions = listOf(stringResource(R.string.ok) to { dismissConflict() }),
                    )
            }
        }
    }

    /** A chip over the picture; it takes no touch, so the controls under it keep working. */
    @Composable
    private fun Chip(
        text: String,
        modifier: Modifier,
    ) {
        Box(
            modifier
                .padding(8.dp)
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = CHIP_SCRIM_ALPHA), MaterialTheme.shapes.small)
                .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Text(text, color = MaterialTheme.colorScheme.onSurface)
        }
    }

    /** Before the emulator view exists the controls are drawn but send nothing. */
    private val noSink: PadSink = {}
    private val heldKeys = HeldKeys()

    @Composable
    private fun libretroSink(view: GLRetroView): PadSink =
        remember(view) {
            padSink(
                sendKey = { action, keyCode -> view.sendKeyEvent(action, keyCode) },
                sendDpad = { x, y -> view.sendMotionEvent(GLRetroView.MOTION_SOURCE_DPAD, x, y) },
            )
        }

    private fun PictureRect.inDp(density: Float): Rect =
        Rect(left / density, top / density, (left + width) / density, (top + height) / density)

    /** Hands the stylus to the core as a touch on the game view, which maps it into the picture itself. */
    private fun sendStylus(
        view: GLRetroView?,
        picture: PictureRect,
        event: StylusEvent,
    ) {
        if (view == null) {
            return
        }
        val density = resources.displayMetrics.density
        val step = stylusMotion.map(event, picture.inDp(density), density)
        if (step == null) {
            return
        }
        val now = SystemClock.uptimeMillis()
        if (step.action == StylusAction.DOWN) {
            stylusDownTime = now
        }
        val downTime = stylusDownTime ?: now
        dispatchStylus(view, downTime, now, step.action.toMotionAction(), step.x, step.y)
        if (step.action == StylusAction.UP) {
            stylusDownTime = null
        }
    }

    private fun StylusAction.toMotionAction(): Int =
        when (this) {
            StylusAction.DOWN -> MotionEvent.ACTION_DOWN
            StylusAction.MOVE -> MotionEvent.ACTION_MOVE
            StylusAction.UP -> MotionEvent.ACTION_UP
        }

    private fun dispatchStylus(
        view: GLRetroView,
        downTime: Long,
        eventTime: Long,
        action: Int,
        x: Float,
        y: Float,
    ) {
        val touch = MotionEvent.obtain(downTime, eventTime, action, x, y, 0)
        view.onTouchEvent(touch)
        touch.recycle()
    }

    private fun Rect.asSlot(): SlotDp = SlotDp(left, top, width, height)

    /** The view is exactly the picture, in whole pixels. */
    private fun pictureModifier(rect: PictureRect): Modifier =
        Modifier.offset { IntOffset(rect.left, rect.top) }.layout { measurable, _ ->
            val placeable = measurable.measure(Constraints.fixed(rect.width, rect.height))
            layout(rect.width, rect.height) { placeable.place(0, 0) }
        }

    @Composable
    private fun SaveWriteFailedScreen() {
        val retry = stringResource(R.string.save_retry) to { saveThen { if (closing) finish() } }
        val quit = stringResource(R.string.save_quit_anyway) to { finish() }
        val choose = stringResource(R.string.save_choose_folder) to { pickFolder(PickPurpose.MoveSession) }
        SaveProblemScreen(
            message = stringResource(R.string.save_write_failed, gameName),
            actions = listOf(retry, choose, quit),
        )
    }

    @Composable
    private fun SaveRejectedScreen(rejected: GameState.SaveRejected) {
        val message = if (rejected.wiped) R.string.save_wiped else R.string.save_not_taken
        SaveProblemScreen(
            message = stringResource(message, gameName, rejected.fileSize, rejected.coreSize),
            actions =
                listOf(
                    stringResource(R.string.save_quit) to { finish() },
                    stringResource(R.string.save_play_without_this) to { runAgain() },
                ),
        )
    }

    private fun dismissConflict() {
        if (closing) {
            finish()
        } else {
            runAgain()
        }
    }

    @Composable
    private fun ChooseProgressScreen(choice: GameState.ChooseProgress) {
        val left = stringResource(R.string.resume_choose_left_off, formatDate(choice.autosave.takenAt))
        val saveDate = choice.saveModified
        val saved =
            if (saveDate == null) {
                stringResource(R.string.resume_choose_latest_save)
            } else {
                stringResource(R.string.resume_choose_save, formatDate(saveDate))
            }
        SaveProblemScreen(
            message = stringResource(R.string.resume_choose_title),
            actions =
                listOf(
                    left to { startGame(choice.loaded, choice.autosave.state) },
                    saved to { startGame(choice.loaded) },
                ),
        )
    }

    private fun openPause() {
        val view = retroView
        if (view == null) {
            return
        }
        pauseError = null
        quickRead = null
        loadOptionLists()
        statesAvailable = states?.available == true
        view.renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
        view.audioEnabled = false
        state = GameState.Paused
        rewind?.stop()
        screenshot =
            lifecycleScope.async {
                rewind?.stopAndJoin()
                screenshotPng(view)
            }
        lifecycleScope.launch { quickRead = states?.read(StateKind.Quick) ?: StateRead.Missing }
    }

    private fun releaseGamepad(view: GLRetroView) {
        for (keyCode in heldKeys.releaseAll()) {
            view.sendKeyEvent(KeyEvent.ACTION_UP, keyCode)
        }
        view.sendMotionEvent(GLRetroView.MOTION_SOURCE_DPAD, 0f, 0f)
        view.sendMotionEvent(GLRetroView.MOTION_SOURCE_ANALOG_LEFT, 0f, 0f)
        view.sendMotionEvent(GLRetroView.MOTION_SOURCE_ANALOG_RIGHT, 0f, 0f)
    }

    /** Back to the game: the emulation runs again and the touch controls come back. */
    private fun runAgain() {
        retroView?.renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        retroView?.audioEnabled = true
        screenshot = null
        state = GameState.Running
        applyFastForward()
    }

    private fun applyFastForward() {
        retroView?.frameSpeed = fastForward.frameSpeed
    }

    /** The speed is read again from the settings each time, so a change made since is taken. */
    private fun toggleFastForward() {
        val speed = Settings(this).fastForwardSpeed
        fastForward = fastForward.withSpeed(speed).toggled()
        applyFastForward()
    }

    /** What the action buttons do: the same as the pause panel and the gamepad shortcuts, never sent to the core. */
    private fun onTouchActions(change: ActionChange) {
        if (state != GameState.Running) {
            return
        }
        for (action in change.pressed) {
            pressAction(action)
        }
        if (TouchAction.Rewind in change.released) {
            rewind?.stop()
        }
    }

    /** Runs [action] once a rewind in progress has stopped. */
    private fun stoppingRewind(action: () -> Unit) {
        lifecycleScope.launch {
            rewind?.stopAndJoin()
            action()
        }
    }

    private fun quickSave() = saveState(StateKind.Quick, getString(R.string.pause_quick_saved))

    private fun quickLoad() = loadState(StateKind.Quick, getString(R.string.pause_quick_loaded))

    private fun pressAction(action: TouchAction) {
        when (action) {
            TouchAction.QuickSave -> stoppingRewind(::quickSave)
            TouchAction.QuickLoad -> stoppingRewind(::quickLoad)
            TouchAction.FastForward -> toggleFastForward()
            TouchAction.Rewind -> rewind?.start()
            TouchAction.Screen -> switchDsScreen()
            TouchAction.Menu -> openPause()
        }
    }

    private fun isOneScreen(): Boolean = dsView(areaLandscape) is DsView.OneScreen

    /** Shows the other screen of a one screen layout and keeps it for the next launch of the game. */
    private fun switchDsScreen() {
        if (!isOneScreen()) {
            return
        }
        shownDsScreen = shownDsScreen.other()
        val screen = shownDsScreen
        lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) { dsLastScreens.set(gameKey, screen) }
            if (!saved) {
                Log.w(LOG_TAG, "Cannot keep the shown screen of $gameKey")
            }
        }
    }

    private fun fastForwardAndResume() {
        if (stateBusy) {
            return
        }
        toggleFastForward()
        runAgain()
    }

    /** The picture of the game as a PNG, or no bytes when the system cannot take it. */
    private suspend fun screenshotPng(view: GLRetroView): ByteArray {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N || view.width == 0 || view.height == 0) {
            return ByteArray(0)
        }
        val scale = min(1f, SCREENSHOT_MAX_WIDTH.toFloat() / view.width)
        val bitmap =
            Bitmap.createBitmap(
                max(1, (view.width * scale).toInt()),
                max(1, (view.height * scale).toInt()),
                Bitmap.Config.ARGB_8888,
            )
        val copied =
            try {
                suspendCoroutine { next ->
                    PixelCopy.request(view, bitmap, { next.resume(it) }, Handler(Looper.getMainLooper()))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(LOG_TAG, "Cannot copy the game picture", e)
                PixelCopy.ERROR_UNKNOWN
            }
        if (copied != PixelCopy.SUCCESS) {
            return ByteArray(0)
        }
        return withContext(Dispatchers.Default) {
            val png = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, png)
            png.toByteArray()
        }
    }

    /** The picture taken when the pause opened; no bytes when it could not be taken. */
    private suspend fun pausePicture(): ByteArray {
        val pending = screenshot
        if (pending == null) {
            return ByteArray(0)
        }
        try {
            return pending.await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(LOG_TAG, "Cannot take the game picture", e)
            return ByteArray(0)
        }
    }

    // Only a launch without a known system has no screen kind; it is shown as a handheld.
    private fun screenKind(): ScreenKind = screenOf(system) ?: ScreenKind.Handheld

    private fun gameSize(landscape: Boolean): GameSize {
        val ds = dsView(landscape)
        if (ds != null) {
            return dsGameSize(ds)
        }
        val held = wonderSwan()
        if (held != null) {
            return held.gameSize
        }
        // Unknown system: Game Boy Advance size.
        return gameSizeOf(system) ?: GameSize(240, 160)
    }

    /** The layout of the two screens of a Nintendo DS game in force; null for any other system. */
    private fun dsView(landscape: Boolean): DsView? {
        if (system != DS_SYSTEM) {
            return null
        }
        return resolve(display.dsScreens, landscape, shownDsScreen)
    }

    /** The WonderSwan view of this game as it is held now; null for any other system. */
    private fun wonderSwan(): WonderSwanView? = wonderSwanView(system, overrides.display.consoleHeld)

    /** The id of the touch pad in force: the one of [held] on a WonderSwan, else the system's. */
    private fun padIdOf(held: WonderSwanView?): String {
        if (held == null) {
            return system
        }
        return held.padId
    }

    private fun appOptions(
        view: DsView?,
        held: WonderSwanView?,
    ): Map<String, String> {
        val options = LinkedHashMap<String, String>()
        if (view != null) {
            options.putAll(dsCoreOptions(view))
        }
        if (held != null) {
            options.putAll(held.coreOptions)
        }
        return options
    }

    /** Tells the running core the WonderSwan rotation options that differ from the ones it has. */
    private fun pushWonderSwan(
        view: GLRetroView,
        held: WonderSwanView?,
    ) {
        if (held == null) {
            return
        }
        for ((key, value) in wonderSwanOptionChanges(appliedWonderSwan, held)) {
            changeOption(view, key, value)
        }
        appliedWonderSwan = held
    }

    /** Tells the running core the layout options that differ from the ones it has. */
    private fun pushDsView(
        view: GLRetroView,
        ds: DsView?,
    ) {
        if (ds == null) {
            return
        }
        for ((key, value) in dsOptionChanges(appliedDsView, ds)) {
            changeOption(view, key, value)
        }
        appliedDsView = ds
    }

    private fun currentShaderConfig(): ShaderConfig = shaderConfigOf(shaderFor(display, screenKind(), hdCapable))

    private val systemDisplayRequests = LatestPending<DisplaySettings>()
    private val gameDisplayRequests = LatestPending<DisplayOverrides>()

    /**
     * Takes [value] as the display the controls build on ([recordRequested]) and has it applied. A request made while an
     * earlier one is being applied is replaced by the latest, which the running action then applies. A request made
     * while another kind of state action runs is dropped, as such actions are, and not remembered.
     */
    private fun <T> applyLatest(
        requests: LatestPending<T>,
        value: T,
        recordRequested: () -> Unit,
        apply: suspend (GLRetroView, T) -> Unit,
    ) {
        if (!requests.offer(value)) {
            recordRequested()
            return
        }
        val started =
            stateAction {
                try {
                    val view = retroView
                    var next = requests.take()
                    while (view != null && next != null) {
                        pauseError = null
                        apply(view, next)
                        next = requests.take()
                    }
                } finally {
                    requests.stop()
                }
            }
        if (!started) {
            requests.stop()
            return
        }
        recordRequested()
    }

    /** Saves the new display of the system and draws the paused picture with it, without advancing the game. */
    private fun changeDisplay(value: DisplaySettings) {
        applyLatest(systemDisplayRequests, value, recordRequested = { systemDisplay = value }) { view, latest ->
            saveConfig { it.setSystemDisplay(system, latest) }
            redrawWithoutAdvancing(view, overrides.display.over(latest))
        }
    }

    private fun loadOptionLists() {
        val core = coreOfIntent()
        if (core != null) {
            optionCatalog = listedOptions(coreOptions.catalog(core.id), system)
        }
        val store = configStore
        if (store == null || !configReached) {
            return
        }
        lifecycleScope.launch {
            val values = store.systemValues(system)
            if (values is ConfigResult.Ready) {
                systemOptionValues = values.value
            } else {
                configReached = false
                toastLong(R.string.config_unreachable_game)
            }
        }
    }

    /** Sets or clears this game's value of one core option and tells the running core at once. */
    private fun changeGameOption(
        option: CoreOption,
        value: String?,
    ) {
        stateAction {
            val before = overrides
            val after = withOption(before, option.key, value)
            saveConfig { it.changeGame(configGame()) { current -> withOption(current, option.key, value) } }
            overrides = after
            pushOptions(before, after)
        }
    }

    private fun pushOptions(
        before: GameOverrides,
        after: GameOverrides,
    ) {
        val view = retroView
        if (view == null) {
            return
        }
        for ((key, value) in changedValues(optionCatalog, systemOptionValues, before, after)) {
            changeOption(view, key, value)
        }
    }

    /** Saves this game's own display fields and draws the paused picture with them. */
    private fun changeGameDisplay(value: DisplayOverrides) {
        applyLatest(
            gameDisplayRequests,
            value,
            recordRequested = { overrides = overrides.copy(display = value) },
        ) { view, latest ->
            saveConfig { it.changeGame(configGame()) { current -> current.copy(display = latest) } }
            pushWonderSwan(view, wonderSwan())
            redrawWithoutAdvancing(view, latest.over(systemDisplay))
        }
    }

    /** Takes back every override of this game, core options and display, and applies the system values. */
    private fun resetGameOptions() {
        stateAction {
            val view = retroView
            if (view == null) {
                return@stateAction
            }
            val before = overrides
            saveConfig { it.resetGame(configGame()) }
            overrides = GameOverrides.NONE
            pushOptions(before, GameOverrides.NONE)
            redrawWithoutAdvancing(view, systemDisplay)
        }
    }

    private fun gameOptionsActions() =
        GameOptionsActions(
            rows = optionRows(optionCatalog, systemOptionValues, overrides),
            display = overrides.display,
            saved = configReached,
            systemDisplay = systemDisplay,
            screen = screenKind(),
            gameSize = gameSize(areaLandscape),
            hasDsScreens = system == DS_SYSTEM,
            hasConsoleHeld = wonderSwan() != null,
            onOption = { option, value -> changeGameOption(option, value) },
            onDisplay = { changeGameDisplay(it) },
        )

    private suspend fun redrawWithoutAdvancing(
        view: GLRetroView,
        value: DisplaySettings,
    ) {
        val result =
            redrawPaused(
                snapshot = { readFromCore { view.serializeState() } },
                applyDisplay = { applyDisplay(view, value) },
                drawFrame = { drawOneFrame(view) },
                restore = { unserialize(view, it) },
            )
        when (result) {
            PausedRedraw.Redrawn -> Unit
            PausedRedraw.NotRedrawn -> pauseError = getString(R.string.pause_display_failed)
            PausedRedraw.RestoreFailed -> Log.w(LOG_TAG, "Cannot put the game back after the redraw")
        }
    }

    /** Sets the shader and the layout, and returns when the view has its new surface size (or after the timeout). */
    private suspend fun applyDisplay(
        view: GLRetroView,
        value: DisplaySettings,
    ) {
        display = value
        view.shader = currentShaderConfig()
        val taken =
            awaitLayout({ layoutTaken(view, value, gameSize(areaLandscape)) }, SURFACE_POLL_MS, REDRAW_TIMEOUT_MS)
        if (!taken) {
            Log.w(LOG_TAG, "The game view did not take its new size in time")
        }
    }

    /** True once the view was given the layout of [value] and [size] and its surface has the buffer size of that layout. */
    private fun layoutTaken(
        view: GLRetroView,
        value: DisplaySettings,
        size: GameSize,
    ): Boolean {
        val picture = appliedPicture
        if (picture == null) {
            return false
        }
        val frame = view.holder.surfaceFrame
        return picture.isTaken(value, size, frame.width(), frame.height())
    }

    private suspend fun drawOneFrame(view: GLRetroView): Boolean =
        awaitNextFrame(
            events = view.getGLRetroEvents(),
            isFrame = { it is GLRetroView.GLRetroEvents.FrameRendered },
            render = view::requestRender,
            timeoutMillis = REDRAW_TIMEOUT_MS,
        )

    private fun restart() {
        stateAction {
            val view = retroView
            if (view == null) {
                return@stateAction
            }
            val done = readFromCore { view.reset() }
            if (done == null) {
                pauseError = getString(R.string.pause_restart_failed)
                return@stateAction
            }
            rewind?.clear()
            runAgain()
        }
    }

    private fun touchEditSetup(
        padId: String,
        default: TouchPlacement,
        entry: CustomLayout,
        profileId: Int,
        opacity: Float,
        area: Rect,
    ) = TouchEditSetup(
        default,
        entry,
        profileId,
        area,
        opacity,
        availableActions(statesAvailable, rewind != null, isOneScreen()),
        vibrateOnTouch,
        padId,
    ) { id, landscape, change, opacity -> saveTouchLayout(padId, id, landscape, change, opacity) }

    /** Writes to the profile the editor opened on; if it was deleted meanwhile nothing is written and the game keeps its profile. */
    private fun saveTouchLayout(
        padId: String,
        profileId: Int,
        landscape: Boolean,
        change: LayoutChange,
        opacity: Float,
    ) {
        when (change) {
            LayoutChange.Keep -> Unit
            LayoutChange.Clear -> profiles.updateLayout(padId, landscape, profileId, null)
            is LayoutChange.Store -> profiles.updateLayout(padId, landscape, profileId, change.layout)
        }
        profiles.updateOpacity(padId, landscape, profileId, opacity)
        touchLayoutVersion++
    }

    /** The profile choices of the pause panel for the profile [used] in this orientation; null without touch controls. */
    private fun profileActions(
        padId: String,
        used: TouchProfile,
        landscape: Boolean,
        touch: Boolean,
    ): ProfileActions? {
        if (!touch) {
            return null
        }
        return ProfileActions(
            usedName = used.name,
            options = {
                val defaultId = profiles.defaultId(padId, landscape)
                profileOptions(profiles.list(padId, landscape), defaultId, used.id)
            },
            gamesOfUsed = { profiles.gamesUsing(padId, landscape, used.id) },
            newName = { newProfileName(profiles.list(padId, landscape)) },
            onPick = { pickProfile(padId, landscape, it) },
            onCreate = { name, fromUsed -> createProfile(padId, used, landscape, name, fromUsed) },
            onRename = { name ->
                profiles.rename(padId, landscape, used.id, name)
                touchLayoutVersion++
            },
            onDelete = {
                profiles.delete(padId, landscape, used.id)
                touchLayoutVersion++
            },
        )
    }

    private fun pickProfile(
        padId: String,
        landscape: Boolean,
        id: Int,
    ) {
        if (id == profiles.defaultId(padId, landscape)) {
            profiles.unassign(padId, landscape, gameKey)
        } else {
            profiles.assign(padId, landscape, gameKey, gameName, id)
        }
        touchLayoutVersion++
    }

    private fun createProfile(
        padId: String,
        used: TouchProfile,
        landscape: Boolean,
        name: String,
        fromUsed: Boolean,
    ) {
        var from: TouchProfile? = null
        if (fromUsed) {
            from = used
        }
        profiles.createAssigned(padId, landscape, name, from, gameKey, gameName)
        touchLayoutVersion++
    }

    /** Editing the controls keeps the screen the way it is: a turn would move them under the finger. */
    private fun lockOrientation(locked: Boolean) {
        if (locked) {
            orientationBeforeEdit = requestedOrientation
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
        } else {
            requestedOrientation = orientationBeforeEdit
        }
    }

    private fun pauseActions(
        touchEdit: TouchEditSetup,
        profileActions: ProfileActions?,
    ) = PauseActions(
        quick = quickRead,
        statesAvailable = statesAvailable,
        error = pauseError,
        gameTitle = gameName,
        system = system,
        loadSlots = { states?.slots() },
        onResume = { resumeWhenIdle() },
        fastForward = fastForward,
        onFastForward = { fastForwardAndResume() },
        oneScreen = isOneScreen(),
        onSwitchScreen = { switchDsScreen() },
        onQuickSave = { saveState(StateKind.Quick, getString(R.string.pause_quick_saved)) },
        onQuickLoad = { loadState(StateKind.Quick, getString(R.string.pause_quick_loaded)) },
        onSaveSlot = { saveState(StateKind.Slot(it), getString(R.string.pause_slot_saved, it)) },
        onLoadSlot = { loadState(StateKind.Slot(it), getString(R.string.pause_slot_loaded, it)) },
        display = systemDisplay,
        hdCapable = hdCapable,
        screen = screenKind(),
        gameSize = gameSize(areaLandscape),
        onDisplayChange = { changeDisplay(it) },
        gameOptions = gameOptionsActions(),
        onResetGameOptions = { resetGameOptions() },
        touchEdit = touchEdit,
        profiles = profileActions,
        onTouchEditing = { lockOrientation(it) },
        onRestart = { restart() },
        onQuit = { quitWhenIdle() },
    )

    // A state action still running owns the pause: leaving now would let it act on another screen.
    private fun resumeWhenIdle() {
        if (stateBusy) {
            return
        }
        runAgain()
    }

    private fun quitWhenIdle() {
        if (stateBusy) {
            return
        }
        closing = true
        saveThen { finish() }
    }

    /** Runs one state action at a time; its failure text stays in the panel. */
    private fun stateAction(action: suspend () -> Unit): Boolean {
        if (stateBusy) {
            return false
        }
        stateBusy = true
        pauseError = null
        lifecycleScope.launch {
            try {
                action()
            } finally {
                stateBusy = false
            }
        }
        return true
    }

    private fun saveState(
        kind: StateKind,
        message: String,
    ) {
        stateAction {
            val view = retroView
            val current = states
            if (view == null || current == null) {
                return@stateAction
            }
            val png = statePicture(view)
            val outcome = current.write(kind, png, saveRamNow(view)) { view.serializeState() }
            if (outcome is StateSaving.Failed) {
                Log.w(LOG_TAG, "Cannot write the state of $gameName", outcome.cause)
            }
            afterStateAction(outcome == StateSaving.Saved, message, R.string.pause_save_failed)
        }
    }

    /** The picture of the pause, or the live one when the state is saved while the game runs. */
    private suspend fun statePicture(view: GLRetroView): ByteArray {
        if (state == GameState.Running) {
            return screenshotPng(view)
        }
        return pausePicture()
    }

    private fun loadState(
        kind: StateKind,
        message: String,
    ) {
        stateAction {
            val view = retroView
            val loading = states?.load(kind)
            val loaded = view != null && loading is StateLoading.Loaded && unserialize(view, loading.state)
            if (loaded) {
                rewind?.clear()
            }
            afterStateAction(loaded, message, R.string.pause_load_failed)
        }
    }

    /** On success the game goes on with [message]; on failure the panel says what failed. */
    private fun afterStateAction(
        succeeded: Boolean,
        message: String,
        failure: Int,
    ) {
        if (succeeded) {
            toast(message)
            if (state == GameState.Paused) {
                runAgain()
            }
        } else if (state == GameState.Running) {
            toast(failure)
        } else {
            pauseError = getString(failure)
        }
    }

    private suspend fun saveRamNow(view: GLRetroView): ByteArray? {
        try {
            return readFromCore { view.serializeSRAM() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(LOG_TAG, "Cannot read the save memory", e)
            return null
        }
    }

    /** False when the core refuses the state or does not answer in time. */
    private suspend fun unserialize(
        view: GLRetroView,
        bytes: ByteArray,
    ): Boolean {
        try {
            return readFromCore { view.unserializeState(bytes) } == true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(LOG_TAG, "Cannot restore the state", e)
            return false
        }
    }

    @Composable
    private fun ErrorScreen() {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.game_error), style = MaterialTheme.typography.titleMedium)
            AppButton(ButtonKind.Primary, { finish() }, Modifier.padding(top = 16.dp)) {
                Text(stringResource(R.string.game_back))
            }
        }
    }

    /** A message and its buttons in order; the first one has the focus so a gamepad can act. */
    @Composable
    private fun SaveProblemScreen(
        message: String,
        actions: List<Pair<String, () -> Unit>>,
    ) {
        val firstFocus = remember { FocusRequester() }
        LaunchedEffect(Unit) { firstFocus.requestFocus() }
        Column(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(message, style = MaterialTheme.typography.titleMedium)
            folderMessage?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            val first = actions.first()
            AppButton(ButtonKind.Primary, first.second, Modifier.padding(top = 16.dp).focusRequester(firstFocus)) {
                Text(first.first)
            }
            for (action in actions.drop(1)) {
                AppButton(ButtonKind.Secondary, action.second, Modifier.padding(top = 8.dp)) { Text(action.first) }
            }
        }
    }

    private fun playWithoutSaving() {
        saves?.playWithoutSaving()
        states?.playWithoutSaving()
        startGame(null)
    }

    private fun routeOfKey(
        keyCode: Int,
        event: KeyEvent,
    ): Route = padRouting.routeOf(event.device?.name, keyCode)

    override fun onKeyDown(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean {
        if (!isGamepad(event.source)) {
            return super.onKeyDown(keyCode, event)
        }
        analogTriggers.keyDown(event.deviceId, keyCode, event.repeatCount)
        val route =
            pressedKeys.down(
                event.deviceId,
                keyCode,
                event.repeatCount > 0,
                usableNow(routeOfKey(keyCode, event), keyCode),
            )
        when (route) {
            is Route.Game -> return sendGameKey(route.button, event, true)
            Route.Unmapped -> return forwardUnmappedKey(keyCode, event, true)
            Route.Pause, Route.FastForward, Route.Rewind, Route.DsScreen ->
                return runShortcut(route, event.repeatCount == 0)
        }
    }

    override fun onKeyUp(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean {
        if (!isGamepad(event.source)) {
            return super.onKeyUp(keyCode, event)
        }
        val route = pressedKeys.up(event.deviceId, keyCode) ?: routeOfKey(keyCode, event)
        when (route) {
            is Route.Game -> return sendGameKey(route.button, event, false)
            Route.Unmapped -> return forwardUnmappedKey(keyCode, event, false)
            Route.Pause, Route.FastForward, Route.Rewind, Route.DsScreen -> return releaseShortcut(route)
        }
    }

    private fun usableNow(
        route: Route,
        keyCode: Int,
    ): Route = usableRoute(route, keyCode, state == GameState.Running, state.forwardsToCore())

    private fun sendGameKey(
        button: PadButton,
        event: KeyEvent,
        down: Boolean,
    ): Boolean {
        val sent = keyCodeOf(button)
        if (sent == null || !state.forwardsToCore()) {
            return true
        }
        if (down) {
            heldKeys.down(sent)
            retroView?.onKeyDown(sent, event)
        } else {
            heldKeys.up(sent)
            retroView?.onKeyUp(sent, event)
        }
        return true
    }

    /**
     * A key no role holds still reaches the core while it runs, except Back, which keeps opening the pause panel, and
     * the key of a console button, which the core would read as that button.
     */
    private fun forwardUnmappedKey(
        keyCode: Int,
        event: KeyEvent,
        down: Boolean,
    ): Boolean {
        if (!state.forwardsToCore() || keyCode == KeyEvent.KEYCODE_BACK) {
            return superKey(keyCode, event, down)
        }
        if (swallowsUnmapped(system, keyCode)) {
            return true
        }
        if (down) {
            heldKeys.down(keyCode)
            return retroView?.onKeyDown(keyCode, event) ?: false
        }
        heldKeys.up(keyCode)
        return retroView?.onKeyUp(keyCode, event) ?: false
    }

    private fun superKey(
        keyCode: Int,
        event: KeyEvent,
        down: Boolean,
    ): Boolean {
        if (down) {
            return super.onKeyDown(keyCode, event)
        }
        return super.onKeyUp(keyCode, event)
    }

    /** Pause, fast forward, rewind and the DS screen switch act on a new press; the core never sees them. */
    private fun runShortcut(
        route: Route,
        newPress: Boolean,
    ): Boolean {
        if (!newPress) {
            return true
        }
        when (route) {
            Route.Pause -> openPause()
            Route.FastForward -> if (state == GameState.Running) toggleFastForward()
            Route.Rewind -> rewind?.start()
            Route.DsScreen -> if (state == GameState.Running) switchDsScreen()
            is Route.Game, Route.Unmapped -> Unit
        }
        return true
    }

    private fun releaseShortcut(route: Route): Boolean {
        when (route) {
            Route.Rewind -> rewind?.stop()
            is Route.Game, Route.Pause, Route.FastForward, Route.DsScreen, Route.Unmapped -> Unit
        }
        return true
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (isGamepad(event.source)) {
            readTriggers(event)
            if (state.forwardsToCore()) {
                return retroView?.onGenericMotionEvent(withoutTriggerAxes(event)) ?: false
            }
        }
        return super.onGenericMotionEvent(event)
    }

    /** An analog trigger acts as the key it stands for, routed by the pad that pulled it. */
    private fun readTriggers(event: MotionEvent) {
        val values = readTriggers(event::getAxisValue)
        for (edge in analogTriggers.edges(event.deviceId, values.left, values.right)) {
            val current = padRouting.routeOf(event.device?.name, edge.keyCode)
            if (edge.pressed) {
                runTrigger(
                    pressedKeys.down(event.deviceId, edge.keyCode, false, usableNow(current, edge.keyCode)),
                    true,
                )
            } else {
                runTrigger(pressedKeys.up(event.deviceId, edge.keyCode) ?: current, false)
            }
        }
    }

    private fun runTrigger(
        route: Route,
        pressed: Boolean,
    ) {
        when (route) {
            is Route.Game -> sendTriggerKey(route.button, pressed)
            Route.Unmapped -> Unit
            Route.Pause, Route.FastForward, Route.Rewind, Route.DsScreen -> {
                if (pressed) {
                    runShortcut(route, true)
                } else {
                    releaseShortcut(route)
                }
            }
        }
    }

    private fun sendTriggerKey(
        button: PadButton,
        pressed: Boolean,
    ) {
        val sent = keyCodeOf(button)
        val view = retroView
        if (sent != null && view != null && state.forwardsToCore()) {
            triggerKey(view, sent, pressed)
        }
    }

    private fun triggerKey(
        view: GLRetroView,
        sent: Int,
        pressed: Boolean,
    ) {
        if (pressed) {
            heldKeys.down(sent)
            view.sendKeyEvent(KeyEvent.ACTION_DOWN, sent)
        } else {
            heldKeys.up(sent)
            view.sendKeyEvent(KeyEvent.ACTION_UP, sent)
        }
    }

    /** What the core may see of [event]: the trigger axes are zeroed, they travel as keys. */
    private fun withoutTriggerAxes(event: MotionEvent): MotionEvent {
        if (TRIGGER_AXES.all { event.getAxisValue(it) == 0f }) {
            return event
        }
        val coords = MotionEvent.PointerCoords()
        event.getPointerCoords(0, coords)
        for (axis in TRIGGER_AXES) {
            coords.setAxisValue(axis, 0f)
        }
        val properties = MotionEvent.PointerProperties()
        event.getPointerProperties(0, properties)
        return MotionEvent.obtain(
            event.downTime,
            event.eventTime,
            event.action,
            1,
            arrayOf(properties),
            arrayOf(coords),
            event.metaState,
            event.buttonState,
            event.xPrecision,
            event.yPrecision,
            event.deviceId,
            event.edgeFlags,
            event.source,
            event.flags,
        )
    }

    companion object {
        private const val EXTRA_ROM_PATH = "rom_path"
        private const val EXTRA_CORE = "core"
        private const val EXTRA_SYSTEM = "system"
        private const val EXTRA_GAME_NAME = "game_name"
        private const val EXTRA_GAME_KEY = "game_key"
        private const val EXTRA_ROM_NAME = "rom_name"
        private const val EXTRA_FROM_AUTOSAVE = "from_autosave"

        // The game process outlives a finishing screen when a new one already started in it.
        private val liveScreens = AtomicInteger()

        fun intent(
            context: Context,
            rom: RomResolution.Prepared,
            gameName: String,
            gameKey: String?,
            romName: String,
        ): Intent =
            Intent(context, GameActivity::class.java)
                .putExtra(EXTRA_GAME_KEY, gameKey)
                .putExtra(EXTRA_ROM_NAME, romName)
                .putExtra(EXTRA_ROM_PATH, rom.file.absolutePath)
                .putExtra(EXTRA_CORE, rom.core.name)
                .putExtra(EXTRA_SYSTEM, rom.system)
                .putExtra(EXTRA_GAME_NAME, gameName)

        /** Starts the crashed game again, from its autosave when there is one. */
        fun restartIntent(
            context: Context,
            marker: CrashMarker,
        ): Intent =
            Intent(context, GameActivity::class.java)
                .putExtra(EXTRA_FROM_AUTOSAVE, true)
                .putExtra(EXTRA_ROM_PATH, marker.romPath)
                .putExtra(EXTRA_CORE, marker.core)
                .putExtra(EXTRA_SYSTEM, marker.system)
                .putExtra(EXTRA_GAME_NAME, marker.gameName)
                .putExtra(EXTRA_GAME_KEY, marker.gameKey)
                .putExtra(EXTRA_ROM_NAME, marker.romName)
    }
}
