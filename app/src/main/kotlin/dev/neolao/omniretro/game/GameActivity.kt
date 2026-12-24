package dev.neolao.omniretro.game

import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.hardware.display.DisplayManager
import android.hardware.input.InputManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.Process
import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.PixelCopy
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.swordfish.libretrodroid.ShaderConfig
import dev.neolao.omniretro.OmniRetroApplication
import dev.neolao.omniretro.R
import dev.neolao.omniretro.bios.systemDirectory
import dev.neolao.omniretro.display.ArcadeView
import dev.neolao.omniretro.display.DS_SYSTEM
import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.display.DsLayout
import dev.neolao.omniretro.display.DsScreen
import dev.neolao.omniretro.display.DsView
import dev.neolao.omniretro.display.PictureRect
import dev.neolao.omniretro.display.SlotDp
import dev.neolao.omniretro.display.WonderSwanView
import dev.neolao.omniretro.display.arcadeView
import dev.neolao.omniretro.display.dsOptionChanges
import dev.neolao.omniretro.display.other
import dev.neolao.omniretro.display.pictureAspect
import dev.neolao.omniretro.display.pictureLayout
import dev.neolao.omniretro.display.pictureSlot
import dev.neolao.omniretro.display.resolve
import dev.neolao.omniretro.display.shaderFor
import dev.neolao.omniretro.display.wonderSwanOptionChanges
import dev.neolao.omniretro.display.wonderSwanView
import dev.neolao.omniretro.folder.FileFolder
import dev.neolao.omniretro.folder.Folder
import dev.neolao.omniretro.gamepad.AnalogTriggers
import dev.neolao.omniretro.gamepad.PadMapping
import dev.neolao.omniretro.gamepad.Route
import dev.neolao.omniretro.gamepad.keyCodeOf
import dev.neolao.omniretro.gamepad.readTriggers
import dev.neolao.omniretro.library.GameKey
import dev.neolao.omniretro.library.arcadeKey
import dev.neolao.omniretro.options.CoreOption
import dev.neolao.omniretro.options.DisplayOverrides
import dev.neolao.omniretro.options.GameOverrides
import dev.neolao.omniretro.options.MULTITAPS
import dev.neolao.omniretro.options.Multitap
import dev.neolao.omniretro.options.TiltControl
import dev.neolao.omniretro.options.TiltSetting
import dev.neolao.omniretro.options.changedValues
import dev.neolao.omniretro.options.effectiveMultitap
import dev.neolao.omniretro.options.listedOptions
import dev.neolao.omniretro.options.multitapCoreOptions
import dev.neolao.omniretro.options.optionRows
import dev.neolao.omniretro.options.startOptionValues
import dev.neolao.omniretro.options.withOption
import dev.neolao.omniretro.rom.ARCADE_SYSTEM
import dev.neolao.omniretro.rom.Core
import dev.neolao.omniretro.rom.DiscFile
import dev.neolao.omniretro.rom.GameSize
import dev.neolao.omniretro.rom.RomResolution
import dev.neolao.omniretro.rom.ScreenKind
import dev.neolao.omniretro.rom.gameSizeOf
import dev.neolao.omniretro.rom.screenOf
import dev.neolao.omniretro.save.AppSaveData
import dev.neolao.omniretro.save.DiscSaveTakeover
import dev.neolao.omniretro.save.DsvFind
import dev.neolao.omniretro.save.DsvWrite
import dev.neolao.omniretro.save.FolderChoice
import dev.neolao.omniretro.save.SaveDataSession
import dev.neolao.omniretro.save.SaveOpening
import dev.neolao.omniretro.save.SaveRead
import dev.neolao.omniretro.save.backupsFolder
import dev.neolao.omniretro.save.convertDsv
import dev.neolao.omniretro.save.findDsv
import dev.neolao.omniretro.save.openSaveFolder
import dev.neolao.omniretro.save.saveDataFolder
import dev.neolao.omniretro.save.saveFileName
import dev.neolao.omniretro.save.saveLock
import dev.neolao.omniretro.save.savesInFolders
import dev.neolao.omniretro.save.setAsideFolder
import dev.neolao.omniretro.save.syncSaveData
import dev.neolao.omniretro.save.takeOverDiscSave
import dev.neolao.omniretro.settings.ConfigResult
import dev.neolao.omniretro.settings.ConfigStore
import dev.neolao.omniretro.settings.CoreOptionsStore
import dev.neolao.omniretro.settings.DsLastScreens
import dev.neolao.omniretro.settings.FastForwardSpeed
import dev.neolao.omniretro.settings.FolderRole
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
import dev.neolao.omniretro.settings.registerFolderPicker
import dev.neolao.omniretro.settings.saveRoot
import dev.neolao.omniretro.settings.settingsFile
import dev.neolao.omniretro.settings.tickMillis
import dev.neolao.omniretro.settings.writesOn
import dev.neolao.omniretro.state.ResumeDecision
import dev.neolao.omniretro.state.StateFile
import dev.neolao.omniretro.state.StateKind
import dev.neolao.omniretro.state.StateListing
import dev.neolao.omniretro.state.StateRead
import dev.neolao.omniretro.state.decideRestart
import dev.neolao.omniretro.state.decideResume
import dev.neolao.omniretro.state.stateOwnerOf
import dev.neolao.omniretro.touch.ActionChange
import dev.neolao.omniretro.touch.ContentSize
import dev.neolao.omniretro.touch.CustomLayout
import dev.neolao.omniretro.touch.InputDeviceInfo
import dev.neolao.omniretro.touch.PadButton
import dev.neolao.omniretro.touch.Rect
import dev.neolao.omniretro.touch.StylusEvent
import dev.neolao.omniretro.touch.StylusMotion
import dev.neolao.omniretro.touch.TouchAction
import dev.neolao.omniretro.touch.TouchControl
import dev.neolao.omniretro.touch.TouchLayout
import dev.neolao.omniretro.touch.TouchPlacement
import dev.neolao.omniretro.touch.TouchProfile
import dev.neolao.omniretro.touch.applyTo
import dev.neolao.omniretro.touch.availableActions
import dev.neolao.omniretro.touch.dsLayoutOfPadId
import dev.neolao.omniretro.touch.dsPadId
import dev.neolao.omniretro.touch.faceButtonsToHide
import dev.neolao.omniretro.touch.hasGamepad
import dev.neolao.omniretro.touch.hidingAll
import dev.neolao.omniretro.touch.isGamepad
import dev.neolao.omniretro.touch.lowerScreenRect
import dev.neolao.omniretro.touch.newProfileName
import dev.neolao.omniretro.touch.padOf
import dev.neolao.omniretro.touch.playedLayout
import dev.neolao.omniretro.touch.profileOptions
import dev.neolao.omniretro.touch.splitScreen
import dev.neolao.omniretro.touch.touchArea
import dev.neolao.omniretro.touch.touchInUse
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.EdgeToEdgeBars
import dev.neolao.omniretro.ui.OmniRetroTheme
import dev.neolao.omniretro.ui.isTelevision
import dev.neolao.omniretro.ui.sizeAndLimitText
import dev.neolao.omniretro.ui.startFocus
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
import dev.neolao.omniretro.save.gameName as fileGameName

private const val LOG_TAG = "OmniRetro"

/** Pause screenshots are taken at most this wide: they are kept in every state file. */
private const val SCREENSHOT_MAX_WIDTH = 480

/** How long the paused picture waits for its new layout, then for the frame drawn with it. */
internal const val REDRAW_TIMEOUT_MS = 2_000L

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

    /** The core logged a load error for an arcade game: the error screen says why (see [isIncompleteGame]). */
    private var incompleteGame = false

    /** The face buttons the core does not use in this arcade game, known once it started; the touch pad hides them. */
    private var unusedFaceButtons by mutableStateOf<Set<TouchControl.Default>>(emptySet())

    /** Every change of screen goes through this setter: it lets go of the pad and starts or stops the engine. */
    private var state: GameState
        get() = shownState
        set(next) {
            val view = retroView
            if (view != null && releasesPad(shownState, next)) {
                releaseGamepad(view)
            }
            if (view != null && shownState != next) {
                view.running = next.runsEngine()
            }
            shownState = next
            applyRumble()
            applyTilt()
            if (next == GameState.Running) {
                listenToSound()
            } else {
                stopListeningToSound()
            }
        }
    private val launchId = UUID.randomUUID().toString()
    private var retroView by mutableStateOf<CoreSession?>(null)
    private var saves: GameSaves? = null
    private var saveWrite = SaveWrite.LEAVING
    private var saveTicker: Job? = null
    private var states: GameStates? = null
    private var statesAvailable by mutableStateOf(false)
    private var quickRead by mutableStateOf<StateListing?>(null)
    private var pauseError by mutableStateOf<String?>(null)

    /** The discs the core reports, read when the pause opens; empty for a game of fewer than two discs. */
    private var pauseDiscs by mutableStateOf<List<DiscChoice>>(emptyList())

    /** The index of the disc in the drive, read when the pause opens. */
    private var currentDisc by mutableIntStateOf(0)
    private var screenshot: Deferred<ByteArray>? = null

    /** The pause action running, which the panel shows and which refuses the others; null when none runs. */
    private var pauseWork by mutableStateOf<PauseWork?>(null)
    private var display by mutableStateOf(DisplaySettings.DEFAULT)
    private var systemDisplay by mutableStateOf(DisplaySettings.DEFAULT)
    private var overrides by mutableStateOf(GameOverrides.NONE)
    private var optionCatalog by mutableStateOf<List<CoreOption>>(emptyList())
    private var systemOptionValues by mutableStateOf<Map<String, String>>(emptyMap())
    private var appliedPicture by mutableStateOf<AppliedPicture?>(null)
    private val hdCapable by lazy { isHdCapable(this) }
    private var closing = false

    /** The name the saves and states carry: the set's name for a disc set, the file's base name otherwise. */
    private lateinit var saveBaseName: String

    /** The PSP saves of this game; null on the other systems. */
    private var saveData: SaveDataSession? = null

    /** Shown to the player (library title, else [saveBaseName]). */
    private lateinit var gameTitle: String

    /** The save file's name, from [saveBaseName]. */
    private lateinit var saveFile: String
    private lateinit var system: String
    private lateinit var gameKey: String

    /** The arcade list entry of the game zip, by its romset name; null when the list does not know it. */
    private val arcadeGame by lazy {
        val zip = File(intent.getStringExtra(EXTRA_ROM_PATH).orEmpty())
        (application as OmniRetroApplication).arcadeList.game(arcadeKey(zip.name))
    }
    private var configStore: ConfigStore? = null
    private var configReached by mutableStateOf(true)
    private val coreOptions by lazy { CoreOptionsStore(settingsFile(applicationContext)) }
    private val profiles by lazy {
        TouchProfiles(
            settingsFile(applicationContext),
            getString(R.string.profiles_default_name),
            ::numberedProfileName,
        )
    }

    private fun numberedProfileName(number: Int): String = getString(R.string.profiles_numbered_name, number)

    private var pendingPick: PickPurpose? = null

    /** The player answered the DeSmuME save offer of this game: it is not made again in this session. */
    private var dsvAnswered = false
    private var folderMessage by mutableStateOf<String?>(null)
    private val folderPicker = registerFolderPicker { onFolderPicked(it) }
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
    private val chordDetector = PauseChordDetector()
    private val dsLastScreens by lazy { DsLastScreens(settingsFile(applicationContext)) }
    private val stylusMotion = StylusMotion()
    private var rewind by mutableStateOf<RewindDriver?>(null)

    // Read when the screen resumes: the input handlers run for every gamepad event.
    private var padRouting = PadRouting(PadMapping(emptyMap()), emptyMap())
    private val playerPads by lazy { PlayerPads(players()) }
    private val rumbleState = RumbleState()
    private val rumbleMotors by lazy { RumbleMotors(this) }

    // A fixed fact of the device, read once.
    private val television by lazy { isTelevision(this) }
    private val tiltAvailable by lazy { TiltSensor.isAvailable(this) }
    private val tiltOutput = TiltOutput { stick, x, y -> retroView?.motion(stick, x, y) }

    // Created on the first activation: the sensor service exists only once the screen does.
    private var tiltSensor: TiltSensor? = null

    // Held, not read per sensor reading: asking the system for the rotation that often stalls the main thread.
    private var screenTurn = ScreenTurn.R0

    // The manifest handles orientation changes, so a turn from one landscape to the other reaches us only here.
    private val displayListener =
        object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = Unit

            override fun onDisplayRemoved(displayId: Int) = Unit

            override fun onDisplayChanged(displayId: Int) {
                if (displayId == ownDisplayId()) {
                    screenTurn = readScreenTurn()
                }
            }
        }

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
            saveBaseName = ""
        } else {
            saveBaseName = name
        }
        val title = intent.getStringExtra(EXTRA_GAME_TITLE)
        if (title == null) {
            gameTitle = saveBaseName
        } else {
            gameTitle = title
        }
        system = intent.getStringExtra(EXTRA_SYSTEM).orEmpty()
        saveFile = saveFileName(saveBaseName, system)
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
        gameKey = launchKey(intent.getStringExtra(EXTRA_GAME_KEY), intent.getStringExtra(EXTRA_ROM_PATH).orEmpty())
        if (system == DS_SYSTEM) {
            shownDsScreen = dsLastScreens.get(gameKey)
        }
        if (!television) {
            requestedOrientation = Settings(this).gameOrientation.requested
        }
        loadLibraryTitles()
        val aside = openAppFolder("set-aside") { setAsideFolder(filesDir, system) }
        val backups = openAppFolder("backups") { backupsFolder(filesDir, system, create = true) }
        val core = coreOfIntent()
        if (name != null && aside != null && backups != null && core != null) {
            saves = GameSaves(saveFile, aside, backups)
            states = GameStates(saveBaseName, stateOwnerOf(core, Process.is64Bit()))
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

    /**
     * Resolves the save root and reads the game's save from it. When it is [forStart], a disc set without a save first
     * takes over the save of its disc 1 (ADR 036), and the PSP saves of the app and of the folder are first synced (ADR 046).
     * Blocking: off the main thread, under the save lock.
     */
    private fun openSaves(forStart: Boolean): SaveOpening {
        val opening = openSaveFolder(saveRoot(this), system, saveFile)
        if (forStart && opening is SaveOpening.Ready) {
            if (savesInFolders(system)) {
                return syncingSaveData(opening)
            }
            return takingOverDiscSave(opening)
        }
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

    /** The emulator's own saves, which only the PSP keeps by itself in files. */
    private fun appSaveData(): AppSaveData {
        val folder = FileFolder(coreSavesDirectory())
        return AppSaveData(saveDataFolder(folder), folder, saveFolderId = { Settings(this).saveFolderUri.orEmpty() })
    }

    private fun coreSavesDirectory(): File = File(filesDir, "core-saves").apply { mkdirs() }

    private fun syncingSaveData(opening: SaveOpening.Ready): SaveOpening {
        val aside = openAppFolder("set-aside") { setAsideFolder(filesDir, system) }
        val backups = openAppFolder("backups") { backupsFolder(filesDir, system, create = true) }
        if (aside == null || backups == null) {
            return SaveOpening.Failed(IOException("Cannot open the app folders of $system"))
        }
        try {
            val synced = syncSaveData(saveBaseName, appSaveData(), saveDataFolder(opening.saves), aside, backups)
            if (synced.setAsideSaves.isNotEmpty()) {
                Log.w(LOG_TAG, "PSP saves changed on both sides, set aside: ${synced.setAsideSaves}")
                runOnUiThread { toastLong(R.string.psp_saves_set_aside) }
            }
            return SaveOpening.Ready(opening.saves, opening.chosen, synced.save)
        } catch (e: IOException) {
            return SaveOpening.Ready(opening.saves, opening.chosen, SaveRead.Unreadable(e))
        }
    }

    private fun takingOverDiscSave(opening: SaveOpening.Ready): SaveOpening {
        val discName = fileGameName(intent.getStringExtra(EXTRA_ROM_NAME).orEmpty())
        when (val takeover = takeOverDiscSave(opening.saves, saveFile, saveFileName(discName, system))) {
            DiscSaveTakeover.Copied -> return openSaveFolder(saveRoot(this), system, saveFile)
            DiscSaveTakeover.NotNeeded -> Unit
            is DiscSaveTakeover.Failed -> {
                Log.w(LOG_TAG, "Cannot take over the save of $discName for $saveBaseName", takeover.cause)
                runOnUiThread { toastLong(R.string.disc_save_takeover_failed) }
            }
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
        val opening = openSaves(forStart = true)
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
        return findDsv(opening.saves, saveBaseName)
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
                Log.w(LOG_TAG, "Cannot read the DeSmuME save of $saveBaseName", dsvFind.cause)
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
                withContext(Dispatchers.IO) { saveLock.withLock { convertDsv(choice.saves, saveBaseName, choice.raw) } }
            if (write is DsvWrite.Failed) {
                Log.w(LOG_TAG, "Cannot write the converted save of $saveBaseName", write.cause)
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
        return GameId(system, gameKey, romName, gameTitle, coreOfIntent()?.id.orEmpty())
    }

    /** Reads the settings of the system and the game fresh from the active store; the defaults when it cannot be reached. */
    private suspend fun loadConfig() {
        val store = activeConfigStore(applicationContext)
        configStore = store
        val start = loadGameStart(store, configGame())
        systemOptionValues = start.values
        systemDisplay = start.systemDisplay
        overrides = start.overrides
        playerPads.changePlayers(players())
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
            Log.w(LOG_TAG, "Cannot read save $saveFile", read.cause)
            state = GameState.SaveUnreadable
            return
        }
        val loaded = loadedBytes(read)
        if (savesInFolders(system)) {
            saveData = current.startSaveData(saveBaseName, opening.saves, appSaveData())
        } else {
            current.start(opening.saves, loaded)
        }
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
            is ResumeDecision.Resume -> startGame(loaded, decision.file)
            ResumeDecision.AutosaveUnreadable -> {
                toast(R.string.resume_failed)
                startGame(loaded)
            }
            is ResumeDecision.AutosaveOtherCore -> {
                toast(getString(R.string.resume_other_core, decision.coreName))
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
                    opening.saves.find(saveFile)?.modified
                } catch (e: IOException) {
                    Log.w(LOG_TAG, "Cannot date save $saveFile", e)
                    null
                }
            }
        }

    private val focusListener =
        AudioManager.OnAudioFocusChangeListener { change ->
            if (pausesOnFocusChange(change, state)) {
                openPause()
            }
        }

    private val noisyReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context,
                intent: Intent,
            ) {
                if (pausesOnNoisy(state)) {
                    openPause()
                }
            }
        }

    private var focusRequest: AudioFocusRequest? = null
    private var listeningToSound = false

    // Lifecycle reads STARTED during onResume itself, so the screen keeps its own flag.
    private var onScreen = false

    /** While the game runs on screen: asks for the sound and listens for the headset going away. */
    private fun listenToSound() {
        if (listeningToSound || !onScreen) {
            return
        }
        listeningToSound = true
        val audio = getSystemService(AudioManager::class.java)
        val focusResult: Int
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build()
            val request =
                AudioFocusRequest
                    .Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(attributes)
                    .setOnAudioFocusChangeListener(focusListener)
                    .build()
            focusRequest = request
            focusResult = audio.requestAudioFocus(request)
        } else {
            // shortcut: no ducking below Android 8, the game keeps its volume under a short sound; revisit if reported.
            @Suppress("DEPRECATION")
            focusResult =
                audio.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        }
        val noisy = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        ContextCompat.registerReceiver(this, noisyReceiver, noisy, ContextCompat.RECEIVER_NOT_EXPORTED)

        // No focus listener is called for a refused request. The pause is posted: listenToSound runs inside the state
        // setter, and opening the pause there would set the state again before the first assignment ends.
        val granted = focusResult == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        window.decorView.post {
            if (pausesOnFocusRequest(granted, state)) {
                openPause()
            }
        }
    }

    private fun stopListeningToSound() {
        if (!listeningToSound) {
            return
        }
        listeningToSound = false
        val audio = getSystemService(AudioManager::class.java)
        val request = focusRequest
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && request != null) {
            audio.abandonAudioFocusRequest(request)
            focusRequest = null
        } else {
            @Suppress("DEPRECATION")
            audio.abandonAudioFocus(focusListener)
        }
        unregisterReceiver(noisyReceiver)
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
        folderPicker.launch(FolderRole.Save)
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
        val opening = chooseThenOpen(tree, forStart = purpose == PickPurpose.Start)
        if (purpose != PickPurpose.Start || opening !is SaveOpening.Ready) {
            return opening to DsvFind.None
        }
        return opening to findDsvIfNoSave(opening)
    }

    /** Null when the picked folder failed the write probe. */
    private fun chooseThenOpen(
        tree: Uri,
        forStart: Boolean,
    ): SaveOpening? {
        if (chooseSaveFolder(this, tree) == FolderChoice.Refused) {
            return null
        }
        return openSaves(forStart)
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
            Log.w(LOG_TAG, "Cannot read save $saveFile", read.cause)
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
        resume: StateFile? = null,
    ) {
        state = GameState.Loading
        // The emulator reads the PSP saves from its own files.
        val coreSaveRam = if (savesInFolders(system)) null else saveRam
        retroView = buildRetroView(coreSaveRam, resume)
        updateRewind(Settings(this))
    }

    /**
     * Writes the save RAM off the main thread; on failure shows the retry screen, on the first conflict
     * of the session the conflict screen, else runs [onSaved]. The autosave goes right after a written save,
     * with the save RAM it took; its failure is only logged, and toasted when the screen is closing.
     * A [periodic] write leaves the rewind and the autosave alone. Returns the running write, null when none started.
     */
    private fun saveThen(
        periodic: Boolean = false,
        onSaved: () -> Unit,
    ): Job? {
        // After an engine failure there is nothing to read from the core: the problem screen stays, Back just closes.
        if (state == GameState.Error) {
            onSaved()
            return null
        }
        return lifecycleScope.launch {
            if (!periodic) {
                rewind?.stopAndJoin()
            }
            val result = writeSaveRam()
            val outcome = result.outcome
            if (outcome is SaveOutcome.ShowWriteFailed) {
                Log.w(LOG_TAG, "Cannot write save $saveFile", outcome.cause)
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
            if (autosaved is StateSaving.Failed) {
                Log.w(LOG_TAG, "Cannot write the autosave of $saveBaseName", autosaved.cause)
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
            // The retry worked: the write failure screen gives way to the game, unless the screen is closing.
            if (state == GameState.SaveWriteFailed && !closing) {
                runAgain()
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
        return current.save { takeSaveRam(view) }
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
        return current.autosave(enabled, saveRam, discInDrive(view)) { view.serializeState() }
    }

    private val leaveSave = LeaveSave()

    // The save is taken before the view goes away: LibretroDroid only stops its emulation thread on destroy.
    // A finishing screen was already saved by Quit or Back on a problem screen, or the user chose to quit without saving.
    override fun onPause() {
        onScreen = false
        applyRumble()
        applyTilt()
        stopListeningToSound()
        saveTicker?.cancel()
        saveTicker = null
        rewind?.stop()
        if (!isFinishing) {
            // Leaving the screen drops a pending close: a later Retry only saves. Picking a folder is not leaving.
            if (pendingPick == null) {
                closing = false
            }
            if (writesOn(saveWrite, SaveEvent.LEAVE) && leaveSave.claim()) {
                saveThen { }
            }
        }
        getSystemService(InputManager::class.java).unregisterInputDeviceListener(inputDeviceListener)
        getSystemService(DisplayManager::class.java).unregisterDisplayListener(displayListener)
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
            if (writesOn(saveWrite, SaveEvent.LEAVE) && leaveSave.claim()) {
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
        } else {
            // Process survives: release the engine. A killed process frees it itself, without waiting for the emulation thread.
            retroView?.close()
        }
    }

    // Crash recovery is best effort: a marker that cannot be written must not stop the game.
    private fun markRunning() {
        try {
            writeCrashMarker(filesDir, crashMarker())
        } catch (failure: IOException) {
            Log.w(LOG_TAG, "Cannot write the crash marker of $saveBaseName", failure)
        }
    }

    private fun crashMarker() =
        CrashMarker(
            system,
            intent.getStringExtra(EXTRA_CORE).orEmpty(),
            intent.getStringExtra(EXTRA_ROM_PATH).orEmpty(),
            saveBaseName,
            launchId,
            Process.myPid(),
            intent.getStringExtra(EXTRA_GAME_KEY),
            intent.getStringExtra(EXTRA_ROM_NAME),
            gameTitle,
            discFilesOfIntent(),
            discNamesOfIntent(),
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
        onScreen = true
        leaveSave.shown()
        val settings = Settings(this)
        vibrateOnTouch = settings.vibrateOnTouch
        saveWrite = settings.saveWrite
        startSaveTicker(tickMillis(settings.saveWrite, settings.saveInterval))
        applyPadRouting(settings)
        updateRewind(settings)
        getSystemService(InputManager::class.java).registerInputDeviceListener(inputDeviceListener, null)
        getSystemService(DisplayManager::class.java).registerDisplayListener(displayListener, null)
        screenTurn = readScreenTurn()
        refreshGamepadPresence()
        if (state == GameState.Running) {
            listenToSound()
        }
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
                    // The PSP emulator may be writing its files right now, and they are safe in the app already.
                    if (state == GameState.Running && !rewinding && saveData == null) {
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
            (!wanted || current.core !== view || current.windowSeconds != settings.rewindWindow.seconds)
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
                core = view,
                windowSeconds = settings.rewindWindow.seconds,
                isRunning = { state == GameState.Running },
                frameSpeed = { fastForward.frameSpeed },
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

    private fun applyRumble() {
        if (shownState != GameState.Running || !onScreen) {
            rumbleMotors.apply(emptyMap())
            return
        }
        val wanted =
            rumbleState.wanted(
                padOf = { playerPads.deviceOf(it) },
                touchOnPort0 = touchInUse(gamepadPresent, television),
            )
        rumbleMotors.apply(wanted)
    }

    private fun tiltControl(): TiltControl {
        val control = overrides.tilt.control
        if (control in offeredTiltControls()) {
            return control
        }
        return TiltControl.OFF
    }

    private fun offeredTiltControls(): List<TiltControl> {
        if (!tiltAvailable || television) {
            return emptyList()
        }
        return tiltControlsOf(system)
    }

    /** Listens to the tilt only while it drives the game; stopping lets go of the direction it held. */
    private fun applyTilt() {
        val active =
            tiltActive(
                running = shownState == GameState.Running,
                onScreen = onScreen,
                gamepadPresent = gamepadPresent,
                control = tiltControl(),
            )
        if (!active) {
            tiltSensor?.stop()
            tiltOutput.centre()
            return
        }
        var sensor = tiltSensor
        if (sensor == null) {
            sensor = TiltSensor(this) { screenTurn }
            tiltSensor = sensor
        }
        sensor.start { tilt -> tiltOutput.move(tiltControl(), tilt, overrides.tilt.angle) }
    }

    @Suppress("DEPRECATION")
    private fun ownDisplayId(): Int = windowManager.defaultDisplay.displayId

    @Suppress("DEPRECATION")
    private fun readScreenTurn(): ScreenTurn = screenTurnOf(windowManager.defaultDisplay.rotation)

    private fun recalibrateTilt() {
        tiltSensor?.recalibrate()
        toast(R.string.pause_tilt_recalibrated)
        resumeWhenIdle()
    }

    private fun refreshGamepadPresence() {
        val inputManager = getSystemService(InputManager::class.java)
        val devices = inputManager.inputDeviceIds.toList().mapNotNull { inputManager.getInputDevice(it) }
        gamepadPresent = hasGamepad(devices.map { InputDeviceInfo(it.sources, it.isVirtual) })
        val change = playerPads.sync(devices.associate { it.id to it.controllerNumber })
        applyRumble()
        applyTilt()
        if (state == GameState.WaitingForGamepad) {
            if (!mustWaitForGamepad(television, playerPads)) {
                runAgain()
            }
            return
        }
        if (state != GameState.Running) {
            return
        }
        val lostPlayer = change.lostPlayers.firstOrNull()
        val view = retroView
        if (lostPlayer != null) {
            openPause()
            toast(getString(R.string.gamepad_disconnected, lostPlayer))
        } else if (change.portChanged && view != null) {
            releaseGamepad(view)
        }
    }

    /** One entry per disc, in disc order, as the sheet spells it; empty for a copied game. */
    private fun discNamesOfIntent(): List<String> = intent.getStringArrayExtra(EXTRA_DISC_NAMES).orEmpty().toList()

    /** The files of a disc game, as the intent carries them; empty for a copied game. */
    private fun discFilesOfIntent(): List<DiscFile> {
        val paths = intent.getStringArrayExtra(EXTRA_DISC_PATHS).orEmpty()
        val uris = intent.getStringArrayExtra(EXTRA_DISC_URIS).orEmpty()
        return paths.zip(uris).map { (path, uri) -> DiscFile(path, uri) }
    }

    /** The files of a disc game opened read-only from their documents, in order; fails with an exception when one cannot be opened. */
    private fun openDiscs(): List<Pair<String, ParcelFileDescriptor>> {
        val opened = ArrayList<Pair<String, ParcelFileDescriptor>>()
        try {
            for (file in discFilesOfIntent()) {
                val descriptor = contentResolver.openFileDescriptor(Uri.parse(file.documentUri), "r")
                if (descriptor == null) {
                    throw IOException("Cannot open the disc file ${file.documentUri}")
                }
                opened += file.virtualPath to descriptor
            }
        } catch (failure: Exception) {
            opened.forEach { it.second.close() }
            throw failure
        }
        return opened
    }

    private fun coreOfIntent(): Core? = intent.getStringExtra(EXTRA_CORE)?.let { Core.valueOf(it) }

    private fun buildRetroView(
        saveRam: ByteArray?,
        resume: StateFile?,
    ): CoreSession? {
        val romPath = intent.getStringExtra(EXTRA_ROM_PATH)
        val core = coreOfIntent()
        if (romPath == null || core == null) {
            state = GameState.Error
            return null
        }
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            markRunning()
        }
        val catalog = coreOptions.catalog(core.id)
        areaLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val startView = dsView(areaLandscape)
        appliedDsView = startView
        val startWonderSwan = wonderSwan()
        appliedWonderSwan = startWonderSwan
        val appValues = appOptions(startView, startWonderSwan)
        val variables =
            startVariables(startOptionValues(catalog, system, core, systemOptionValues, overrides, appValues))
        val view: CoreSession
        val rumbleCollected = collectsRumble(core, enabled = Settings(this).gameVibration)
        try {
            val discDescriptors = openDiscs()
            view =
                CoreSession(
                    context = this,
                    lifecycle = lifecycle,
                    coreFilePath = File(applicationInfo.nativeLibraryDir, core.libraryFileName).absolutePath,
                    gameFilePath = romPath,
                    discDescriptors = discDescriptors,
                    systemDirectory = systemDirectory(filesDir).apply { mkdirs() }.absolutePath,
                    savesDirectory = coreSavesDirectory().absolutePath,
                    saveRam = saveRam,
                    shader = currentShaderConfig(),
                    variables = variables,
                    rumbleEventsEnabled = rumbleCollected,
                    onAudioUnavailable = { toast(R.string.sound_unavailable) },
                )
        } catch (failure: Exception) {
            Log.e(LOG_TAG, "Cannot start the game session", failure)
            state = GameState.Error
            return null
        }
        if (rumbleCollected) {
            lifecycleScope.launch {
                view.rumbleEvents.collect {
                    rumbleState.record(it.port, it.weak, it.strong)
                    applyRumble()
                }
            }
        }
        lifecycleScope.launch {
            view.errors.first()
            state = GameState.Error
            rewind?.stop()
        }
        lifecycleScope.launch {
            view.frames.first()
            if (isIncompleteGame(system, view.loadErrors())) {
                incompleteGame = true
                state = GameState.Error
                rewind?.stop()
                return@launch
            }
            if (system == ARCADE_SYSTEM) {
                unusedFaceButtons = faceButtonsToHide(view.declaredButtons())
            }
            // First, while the save RAM still has the size it loaded with: a core such as mGBA settles its save type,
            // and shrinks the save RAM, within the next frames.
            val refused = saveRam != null && coreRefusedSave(view, saveRam)
            rememberDeclaredOptions(view, core.id)
            chooseController(view)
            if (resume != null && !restore(view, resume.state, resume.disc)) {
                toast(R.string.resume_failed)
            }
            if (state == GameState.Loading) {
                runOrWait()
            }
            applyFastForward()
            if (saveRam != null && !refused) {
                watchForWipe(view, saveRam)
            }
        }
        return view
    }

    /**
     * Plays every port of the system with the controller [controllerIdOf] picks for it, when the core offers it.
     * Must run before a state is restored (ADR 021).
     */
    private suspend fun chooseController(view: CoreSession) {
        for (port in 0 until players()) {
            val id = controllerIdOf(system, port, multitap(), view.offeredControllers(port))
            if (id != null) {
                view.setControllerType(port, id)
            }
        }
    }

    /** Stores the options the core declares, so the settings can list them; a core that declares none keeps the last list. */
    private suspend fun rememberDeclaredOptions(
        view: CoreSession,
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
        view: CoreSession,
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
        view: CoreSession,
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
        // Paused or waiting meanwhile: the report replaces that screen; any other screen is a problem shown first.
        if (!state.hasStarted()) {
            return
        }
        state = shown
    }

    private fun rejectSave(
        view: CoreSession,
        rejected: GameState.SaveRejected,
    ) {
        saves?.keepOriginal()
        rewind?.stop()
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
            val arcade = arcade()
            val padId = padIdOf(ds, held, arcade)
            val size = gameSize(landscape)
            // A DS, a vertical WonderSwan and a vertical arcade game keep their picture clear of the controls below it in portrait; in landscape they are drawn over the picture.
            val touchLayout =
                TouchLayout(
                    pictureAspect(display.aspect, size),
                    keepClear =
                        ds != null || held?.keepClear == true || arcade?.keepClear == true,
                )
            // A system with no known pad has no touch controls: an empty pad draws and hits nothing.
            val pad = remember(padId) { padOf(padId).orEmpty() }
            val defaultPlacement =
                remember(content, gestureInsets, touchLayout, pad) {
                    splitScreen(content, gestureInsets, touchLayout, pad)
                }
            val area = touchArea(content, gestureInsets)
            // padId is a key: two Nintendo DS screen layouts can share a default placement.
            val profile =
                remember(padId, defaultPlacement, touchLayoutVersion) {
                    profiles.resolve(padId, gameKey, defaultPlacement.landscape)
                }
            val saved = profile.layout
            val opacity = remember(profile) { profile.opacityOr(Settings(this@GameActivity).touchOpacity) }
            val tiltedControls = setOfNotNull(tiltedTouchControl(tiltControl()))
            // The unused face buttons of an arcade game and the control the tilt drives are hidden like the player's own hidden
            // ones: the others stay in place.
            val placement =
                remember(defaultPlacement, saved, unusedFaceButtons, tiltedControls) {
                    playedLayout(defaultPlacement, saved, area)
                        .hidingAll(unusedFaceButtons + tiltedControls)
                        .applyTo(defaultPlacement, area)
                }
            val touch = touchInUse(gamepadPresent, television)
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
                AndroidView(factory = { view.surface }, modifier = pictureModifier(layout.rect))
                val started = state.hasStarted()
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
                    view.surface.holder.setFixedSize(layout.buffer.width, layout.buffer.height)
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
                        message = stringResource(R.string.dsv_convert_title, gameTitle),
                        actions =
                            listOf(
                                stringResource(R.string.dsv_convert_yes) to { convertDsvThenStart(s) },
                                stringResource(R.string.dsv_convert_no) to { startWithoutDsv() },
                            ),
                    )
                GameState.WaitingForGamepad ->
                    SaveProblemScreen(
                        message = stringResource(R.string.game_waiting_for_gamepad),
                        actions = listOf(stringResource(R.string.game_back) to { quitWhenIdle() }),
                    )
                GameState.Error -> ErrorScreen()
                GameState.SaveUnreadable ->
                    SaveProblemScreen(
                        message = stringResource(R.string.save_unreadable, gameTitle),
                        actions =
                            listOf(
                                stringResource(R.string.save_play_without_saving) to { playWithoutSaving() },
                                stringResource(R.string.game_back) to { finish() },
                            ),
                    )
                GameState.SaveWriteFailed -> SaveWriteFailedScreen()
                GameState.FolderUnavailable ->
                    SaveProblemScreen(
                        message = stringResource(R.string.save_folder_unavailable, gameTitle),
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
                        message = stringResource(R.string.save_conflict, gameTitle),
                        actions = listOf(stringResource(R.string.close) to { dismissConflict() }),
                    )
                GameState.SaveBackupFailed ->
                    SaveProblemScreen(
                        message = stringResource(R.string.save_backup_failed, gameTitle),
                        actions = listOf(stringResource(R.string.close) to { dismissConflict() }),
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
    private fun libretroSink(view: CoreSession): PadSink =
        remember(view) {
            padSink(
                sendKey = { action, keyCode -> view.key(action, keyCode) },
                sendDpad = { x, y -> view.motion(Stick.Dpad, x, y) },
                sendRightStick = { x, y -> view.motion(Stick.Right, x, y) },
                sendStick = { stick, x, y -> view.motion(stick, x, y) },
            )
        }

    private fun PictureRect.inDp(density: Float): Rect =
        Rect(left / density, top / density, (left + width) / density, (top + height) / density)

    /** Hands the stylus to the core as a touch on the game view, which maps it into the picture itself. */
    private fun sendStylus(
        view: CoreSession?,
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
        view.touch(step.action, step.x, step.y)
    }

    private fun Rect.asSlot(): SlotDp = SlotDp(left, top, width, height)

    /** The view is exactly the picture, in whole pixels. */
    private fun pictureModifier(rect: PictureRect): Modifier =
        Modifier.offset { IntOffset(rect.left, rect.top) }.layout { measurable, _ ->
            val placeable = measurable.measure(Constraints.fixed(rect.width, rect.height))
            layout(rect.width, rect.height) { placeable.place(0, 0) }
        }

    private fun retrySave() {
        saveThen { if (closing) finish() }
    }

    @Composable
    private fun SaveWriteFailedScreen() {
        val retry = stringResource(R.string.save_retry) to { retrySave() }
        val quit = stringResource(R.string.save_quit_anyway) to { finish() }
        val choose = stringResource(R.string.save_choose_folder) to { pickFolder(PickPurpose.MoveSession) }
        SaveProblemScreen(
            message = stringResource(R.string.save_write_failed, gameTitle),
            actions = listOf(retry, choose, quit),
        )
    }

    @Composable
    private fun SaveRejectedScreen(rejected: GameState.SaveRejected) {
        val message =
            when (rejected.reason()) {
                SaveRejectionReason.WIPED -> R.string.save_wiped
                SaveRejectionReason.TOO_LARGE -> R.string.save_not_taken
                SaveRejectionReason.CHANGED -> R.string.save_changed
            }
        val (fileSize, coreSize) = sizeAndLimitText(rejected.fileSize.toLong(), rejected.coreSize.toLong())
        SaveProblemScreen(
            message = stringResource(message, gameTitle, fileSize, coreSize),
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
                    left to { startGame(choice.loaded, choice.autosave) },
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
        state = GameState.Paused
        rewind?.stop()
        screenshot =
            lifecycleScope.async {
                rewind?.stopAndJoin()
                screenshotPng(view)
            }
        lifecycleScope.launch { quickRead = states?.listing(StateKind.Quick) ?: StateListing.Missing }
        lifecycleScope.launch { readDiscs(view) }
    }

    private suspend fun readDiscs(view: CoreSession) {
        val count = readFromCore { view.discCount() } ?: 0
        if (count < 2) {
            pauseDiscs = emptyList()
            return
        }
        currentDisc = readFromCore { view.currentDisc() } ?: 0
        pauseDiscs = discChoices(count, discNamesOfIntent())
    }

    /** Inserts the disc at [index]; the game stays paused and a notice says it, or the panel says it failed. */
    private fun changeDisc(index: Int) {
        stateAction(PauseWork(PauseEntry.ChangeDisc)) {
            val view = retroView
            val changed = view != null && readFromCore { view.changeDisc(index) } == true
            if (changed) {
                currentDisc = index
                rewind?.clear()
                toast(getString(R.string.pause_disc_inserted, index + 1))
            } else {
                pauseError = getString(R.string.pause_disc_failed)
            }
        }
    }

    private fun releaseGamepad(view: CoreSession) {
        val released = heldKeys.releaseAll()
        for (key in released.keys) {
            view.key(KeyEvent.ACTION_UP, key.code, key.port)
        }
        for (port in released.stickPorts) {
            for (stick in Stick.entries) {
                view.motion(stick, 0f, 0f, port)
            }
        }
    }

    /** Back to the game, or to the wait for a gamepad ([runOrWait]). */
    private fun runAgain() {
        screenshot = null
        runOrWait()
        applyFastForward()
    }

    /** Both ways into Running go through here: a television game without a gamepad on port 0 waits instead. */
    private fun runOrWait() {
        if (mustWaitForGamepad(television, playerPads)) {
            state = GameState.WaitingForGamepad
            return
        }
        saves?.markStarted()
        state = GameState.Running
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
        if (pauseWork != null) {
            return
        }
        toggleFastForward()
        runAgain()
    }

    /** The picture of the game as a PNG, or no bytes when the system cannot take it. */
    private suspend fun screenshotPng(view: CoreSession): ByteArray {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N || view.surface.width == 0 || view.surface.height == 0) {
            return ByteArray(0)
        }
        val scale = min(1f, SCREENSHOT_MAX_WIDTH.toFloat() / view.surface.width)
        val bitmap =
            Bitmap.createBitmap(
                max(1, (view.surface.width * scale).toInt()),
                max(1, (view.surface.height * scale).toInt()),
                Bitmap.Config.ARGB_8888,
            )
        val copied =
            try {
                suspendCoroutine { next ->
                    PixelCopy.request(view.surface, bitmap, { next.resume(it) }, Handler(Looper.getMainLooper()))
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
        val arcade = arcade()
        if (arcade != null) {
            return arcade.gameSize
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

    /** The arcade view of this game; null for any other system. */
    private fun arcade(): ArcadeView? {
        if (system != ARCADE_SYSTEM) {
            return null
        }
        return arcadeView(arcadeGame)
    }

    /** The id the touch controls and their profiles are kept by: the view's own when the console has one, else the system's. */
    private fun padIdOf(
        ds: DsView?,
        held: WonderSwanView?,
        arcade: ArcadeView?,
    ): String {
        if (ds != null) {
            return dsPadId(ds.layout)
        }
        if (held != null) {
            return held.padId
        }
        if (arcade != null) {
            return arcade.padId
        }
        return system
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
        options.putAll(multitapCoreOptions(system, multitap()))
        return options
    }

    /** Tells the running core the WonderSwan rotation options that differ from the ones it has. */
    private suspend fun pushWonderSwan(
        view: CoreSession,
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
    private suspend fun pushDsView(
        view: CoreSession,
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
        work: PauseWork,
        requests: LatestPending<T>,
        value: T,
        recordRequested: () -> Unit,
        apply: suspend (CoreSession, T) -> Unit,
    ) {
        if (!requests.offer(value)) {
            recordRequested()
            return
        }
        val started =
            stateAction(work) {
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
        applyLatest(
            PauseWork(PauseEntry.Display),
            systemDisplayRequests,
            value,
            recordRequested = { systemDisplay = value },
        ) { view, latest ->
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
        stateAction(PauseWork(PauseEntry.GameOptions)) {
            val before = overrides
            val after = withOption(before, option.key, value)
            saveConfig { it.changeGame(configGame()) { current -> withOption(current, option.key, value) } }
            overrides = after
            pushOptions(before, after)
        }
    }

    private suspend fun pushOptions(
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
            PauseWork(PauseEntry.GameOptions),
            gameDisplayRequests,
            value,
            recordRequested = { overrides = overrides.copy(display = value) },
        ) { view, latest ->
            saveConfig { it.changeGame(configGame()) { current -> current.copy(display = latest) } }
            pushWonderSwan(view, wonderSwan())
            redrawWithoutAdvancing(view, latest.over(systemDisplay))
        }
    }

    /** Saves this game's tilt setting; the new setting applies when the game resumes. */
    private fun changeGameTilt(value: TiltSetting) {
        stateAction(PauseWork(PauseEntry.GameOptions)) {
            saveConfig { it.changeGame(configGame()) { current -> current.copy(tilt = value) } }
            overrides = overrides.copy(tilt = value)
        }
    }

    /** Saves this game's adapter for players 3 and 4 and plugs it at once; a game may need a restart to see it. */
    private fun changeGameMultitap(value: Multitap) {
        stateAction(PauseWork(PauseEntry.GameOptions)) {
            saveConfig { it.changeGame(configGame()) { current -> current.copy(multitap = value) } }
            overrides = overrides.copy(multitap = value)
            applyMultitap()
        }
    }

    private fun multitap(): Multitap = effectiveMultitap(system, overrides.multitap)

    private fun players(): Int = playersOf(system, multitap())

    /** Gives the pads the ports of the new number of players, and tells the core the adapter and the controllers. */
    private suspend fun applyMultitap() {
        val portLost = playerPads.changePlayers(players())
        val view = retroView
        if (view == null) {
            return
        }
        if (portLost) {
            releaseGamepad(view)
        }
        for ((key, value) in multitapCoreOptions(system, multitap())) {
            changeOption(view, key, value)
        }
        chooseController(view)
    }

    /** Takes back every override of this game, core options, display, tilt and adapter, and applies the system values. */
    private fun resetGameOptions() {
        stateAction(PauseWork(PauseEntry.GameOptions)) {
            val view = retroView
            if (view == null) {
                return@stateAction
            }
            val before = overrides
            saveConfig { it.resetGame(configGame()) }
            overrides = GameOverrides.NONE
            pushOptions(before, GameOverrides.NONE)
            applyMultitap()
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
            tiltControls = offeredTiltControls(),
            tilt = overrides.tilt.copy(control = tiltControl()),
            multitaps = MULTITAPS[system].orEmpty(),
            multitap = multitap(),
            gamepadPresent = gamepadPresent,
            onOption = { option, value -> changeGameOption(option, value) },
            onDisplay = { changeGameDisplay(it) },
            onTilt = { changeGameTilt(it) },
            onMultitap = { changeGameMultitap(it) },
            television = television,
        )

    private suspend fun redrawWithoutAdvancing(
        view: CoreSession,
        value: DisplaySettings,
    ) {
        val result =
            redrawPaused(
                snapshot = { readFromCore { view.serializeState() } },
                applyDisplay = { applyDisplay(view, value) },
                drawFrame = { view.drawFrame(REDRAW_TIMEOUT_MS) },
                restore = { unserialize(view, it) == RestoreOutcome.Restored },
            )
        when (result) {
            PausedRedraw.Redrawn -> Unit
            PausedRedraw.NotRedrawn -> pauseError = getString(R.string.pause_display_failed)
            PausedRedraw.RestoreFailed -> Log.w(LOG_TAG, "Cannot put the game back after the redraw")
        }
    }

    /** Sets the shader and the layout, and returns when the view has its new surface size (or after the timeout). */
    private suspend fun applyDisplay(
        view: CoreSession,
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
        view: CoreSession,
        value: DisplaySettings,
        size: GameSize,
    ): Boolean {
        val picture = appliedPicture
        if (picture == null) {
            return false
        }
        val frame = view.surface.holder.surfaceFrame
        return picture.isTaken(value, size, frame.width(), frame.height())
    }

    private fun restart() {
        stateAction(PauseWork(PauseEntry.Restart)) {
            val view = retroView
            if (view == null) {
                return@stateAction
            }
            val done = readFromCore { view.reset() }
            if (done != true) {
                pauseError = getString(R.string.pause_restart_failed)
                return@stateAction
            }
            rewind?.clear()
            rumbleState.clear()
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
        availableActions(statesAvailable, rewind != null, dsLayoutOfPadId(padId) == DsLayout.ONE_SCREEN),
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

    /** Empty until read (off the main thread), or when the index is unreadable. */
    @Volatile
    private var libraryTitles: Map<GameKey, String> = emptyMap()

    private fun loadLibraryTitles() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                libraryTitles = (application as OmniRetroApplication).libraryTitles()
            } catch (e: IOException) {
                Log.w(LOG_TAG, "Cannot read the library titles", e)
            }
        }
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
            gamesOfUsed = { profiles.gamesUsing(padId, landscape, used.id, libraryTitles) },
            newName = { newProfileName(profiles.list(padId, landscape), ::numberedProfileName) },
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
            profiles.assign(padId, landscape, gameKey, gameTitle, id)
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
        profiles.createAssigned(padId, landscape, name, from, gameKey, gameTitle)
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
        work = pauseWork,
        gameTitle = gameTitle,
        system = system,
        loadSlots = { states?.slots() },
        onResume = { resumeWhenIdle() },
        fastForward = fastForward,
        onFastForward = { fastForwardAndResume() },
        oneScreen = isOneScreen(),
        onSwitchScreen = { switchDsScreen() },
        discs = pauseDiscs,
        currentDisc = currentDisc,
        onChangeDisc = { changeDisc(it) },
        onQuickSave = { quickSave() },
        onQuickLoad = { quickLoad() },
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
        canRecalibrateTilt = tiltDrives(gamepadPresent, tiltControl()),
        onRecalibrateTilt = { recalibrateTilt() },
        onRestart = { restart() },
        onQuit = { quitWhenIdle() },
        television = television,
    )

    // A state action still running owns the pause: leaving now would let it act on another screen.
    private fun resumeWhenIdle() {
        if (pauseWork != null) {
            return
        }
        runAgain()
    }

    private fun quitWhenIdle() {
        if (pauseWork != null) {
            return
        }
        closing = true
        val saving = saveThen { finish() }
        if (saving == null) {
            return
        }
        // The save may end in a problem screen, and the game then go on: Quit must not stay busy.
        pauseWork = PauseWork(PauseEntry.Quit)
        saving.invokeOnCompletion {
            if (!isFinishing) {
                pauseWork = null
            }
        }
    }

    /** Runs one state action at a time, [work] showing in the panel meanwhile; its failure text stays there. */
    private fun stateAction(
        work: PauseWork,
        action: suspend () -> Unit,
    ): Boolean {
        if (pauseWork != null) {
            return false
        }
        pauseWork = work
        pauseError = null
        lifecycleScope.launch {
            try {
                action()
            } finally {
                pauseWork = null
            }
        }
        return true
    }

    private fun saveState(
        kind: StateKind,
        message: String,
    ) {
        stateAction(saveWork(kind)) {
            val view = retroView
            val current = states
            if (view == null || current == null) {
                return@stateAction
            }
            val png = statePicture(view)
            val outcome = current.write(kind, png, saveRamNow(view), discInDrive(view)) { view.serializeState() }
            if (outcome is StateSaving.Failed) {
                Log.w(LOG_TAG, "Cannot write the state of $saveBaseName", outcome.cause)
            }
            afterStateAction(outcome == StateSaving.Saved, message, R.string.pause_save_failed)
        }
    }

    /** The picture of the pause, or the live one when the state is saved while the game runs. */
    private suspend fun statePicture(view: CoreSession): ByteArray {
        if (state == GameState.Running) {
            return screenshotPng(view)
        }
        return pausePicture()
    }

    private fun loadState(
        kind: StateKind,
        message: String,
    ) {
        stateAction(loadWork(kind)) {
            val view = retroView
            val loading = states?.load(kind)
            val loaded =
                view != null && loading is StateLoading.Loaded && restore(view, loading.state, loading.disc)
            if (loaded) {
                rewind?.clear()
                rumbleState.clear()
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

    private suspend fun saveRamNow(view: CoreSession): ByteArray? {
        try {
            return readFromCore { takeSaveRam(view) }
        } catch (e: IOException) {
            Log.w(LOG_TAG, "Cannot read the saves of $saveBaseName", e)
            return null
        }
    }

    /** The save as the game holds it: the memory of the core, or the files the PSP emulator wrote. */
    private suspend fun takeSaveRam(view: CoreSession): ByteArray? {
        val data = saveData
        if (data == null) {
            return view.serializeSram()
        }
        return withContext(Dispatchers.IO) { data.packSaves() }
    }

    /** The disc in the drive when the core has several, null otherwise: a state records it. */
    private suspend fun discInDrive(view: CoreSession): Int? {
        val count = readFromCore { view.discCount() } ?: 0
        if (count < 2) {
            return null
        }
        return readFromCore { view.currentDisc() }
    }

    /**
     * Puts the disc a state was taken with in the drive, then restores it; false when the core refuses it or does not answer.
     * When the core refuses it, the disc that was in the drive is put back; with no answer nothing is queued, as the core may still take it.
     */
    private suspend fun restore(
        view: CoreSession,
        bytes: ByteArray,
        disc: Int?,
    ): Boolean {
        val previous = readFromCore { view.currentDisc() } ?: 0
        var inserted: Int? = null
        if (disc != null) {
            inserted = insertDisc(view, disc)
        }
        val outcome = unserialize(view, bytes)
        val putBack = discToPutBack(previous, inserted, outcome)
        if (putBack != null && readFromCore { view.changeDisc(putBack) } == true) {
            currentDisc = putBack
        }
        return outcome == RestoreOutcome.Restored
    }

    /**
     * The disc put in the drive, null when none was needed or the core refused it. A core that does not answer in time may
     * still insert it, so the drive counts as holding the requested disc.
     */
    private suspend fun insertDisc(
        view: CoreSession,
        disc: Int,
    ): Int? {
        val count = readFromCore { view.discCount() } ?: 0
        val current = readFromCore { view.currentDisc() } ?: 0
        val index = discToInsert(disc, count, current)
        if (index == null) {
            return null
        }
        val answer = readFromCore { view.changeDisc(index) }
        if (answer == false) {
            return null
        }
        currentDisc = index
        return index
    }

    private suspend fun unserialize(
        view: CoreSession,
        bytes: ByteArray,
    ): RestoreOutcome {
        val answer = readFromCore { view.unserializeState(bytes) }
        if (answer == null) {
            return RestoreOutcome.NoAnswer
        }
        if (answer) {
            return RestoreOutcome.Restored
        }
        return RestoreOutcome.Refused
    }

    @Composable
    private fun ErrorScreen() {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp).startFocus(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val message = if (incompleteGame) R.string.game_incomplete else R.string.game_error
            Text(stringResource(message), style = MaterialTheme.typography.titleMedium)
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
        if (!savesInFolders(system)) {
            startGame(null)
            return
        }
        state = GameState.Loading
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { saveLock.withLock { markPlayedUnsaved() } }
            startGame(null)
        }
    }

    /** The PSP emulator writes its saves whatever happens: those of this game must not replace the ones of the save folder later. */
    private fun markPlayedUnsaved() {
        try {
            appSaveData().markPlayedUnsaved()
        } catch (e: IOException) {
            Log.w(LOG_TAG, "Cannot note that $saveBaseName is played without saving", e)
        }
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
        if (pauseOnChord(event.deviceId, keyCode, event.repeatCount > 0, event.device?.name)) {
            return true
        }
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
        chordDetector.up(event.deviceId, keyCode)
        val route = pressedKeys.up(event.deviceId, keyCode) ?: routeOfKey(keyCode, event)
        when (route) {
            is Route.Game -> return sendGameKey(route.button, event, false)
            Route.Unmapped -> return forwardUnmappedKey(keyCode, event, false)
            Route.Pause, Route.FastForward, Route.Rewind, Route.DsScreen -> return releaseShortcut(route)
        }
    }

    /**
     * Feeds the pause combination of the pad named [padName]; when it completes while the game runs, the key's release
     * becomes a Pause release (nothing) and pause opens. The first key of the combination reached the game already.
     */
    private fun pauseOnChord(
        deviceId: Int,
        keyCode: Int,
        repeat: Boolean,
        padName: String?,
    ): Boolean {
        val completed = chordDetector.down(deviceId, keyCode, repeat, padRouting.pauseChordFor(padName))
        if (!completed || state != GameState.Running) {
            return false
        }
        pressedKeys.down(deviceId, keyCode, repeat = false, Route.Pause)
        openPause()
        return true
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
        sendToCore(sent, event, down)
        return true
    }

    /**
     * A key no role holds still reaches the core while it runs, except Back, which keeps opening the pause panel, and
     * the key of a console button, which the core would read as that button. A pad with no port is consumed, so Android
     * never turns its keys into Back or Enter.
     */
    private fun forwardUnmappedKey(
        keyCode: Int,
        event: KeyEvent,
        down: Boolean,
    ): Boolean {
        if (!state.forwardsToCore() || keyCode == KeyEvent.KEYCODE_BACK) {
            return superKey(keyCode, event, down)
        }
        if (swallowsUnmapped(system, keyCode) || playerPads.portOf(event.deviceId) == null) {
            return true
        }
        return sendToCore(keyCode, event, down)
    }

    private fun sendToCore(
        keyCode: Int,
        event: KeyEvent,
        down: Boolean,
    ): Boolean = sendKeyToCore(keyCode, playerPads.portOf(event.deviceId), down)

    /** Sends [keyCode] as the core wants it and records it as held; false when the core takes no such key. */
    private fun sendKeyToCore(
        keyCode: Int,
        port: Int?,
        down: Boolean,
    ): Boolean {
        val view = retroView
        if (view == null) {
            return false
        }
        val key = heldKeys.key(keyCode, port, down)
        if (key == null) {
            return false
        }
        if (down) {
            view.key(KeyEvent.ACTION_DOWN, key.code, key.port)
        } else {
            view.key(KeyEvent.ACTION_UP, key.code, key.port)
        }
        return true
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
                sendMotion(event)
                return false
            }
        }
        return super.onGenericMotionEvent(event)
    }

    private fun sendMotion(event: MotionEvent) {
        val view = retroView
        if (view == null) {
            return
        }
        val port = playerPads.portOf(event.deviceId)
        for (move in heldKeys.sticks(event.source, port, event::getAxisValue)) {
            view.motion(move.stick, move.x, move.y, move.port)
        }
    }

    /** An analog trigger acts as the key it stands for, routed by the pad that pulled it. */
    private fun readTriggers(event: MotionEvent) {
        val values = readTriggers(event::getAxisValue)
        val port = playerPads.portOf(event.deviceId)
        for (edge in analogTriggers.edges(event.deviceId, values.left, values.right)) {
            val current = padRouting.routeOf(event.device?.name, edge.keyCode)
            if (edge.pressed) {
                if (pauseOnChord(event.deviceId, edge.keyCode, repeat = false, event.device?.name)) {
                    continue
                }
                val route =
                    pressedKeys.down(
                        event.deviceId,
                        edge.keyCode,
                        repeat = false,
                        usableNow(current, edge.keyCode),
                    )
                runTrigger(route, true, port)
            } else {
                chordDetector.up(event.deviceId, edge.keyCode)
                val route = pressedKeys.up(event.deviceId, edge.keyCode) ?: current
                runTrigger(route, false, port)
            }
        }
    }

    private fun runTrigger(
        route: Route,
        pressed: Boolean,
        port: Int?,
    ) {
        when (route) {
            is Route.Game -> sendTriggerKey(route.button, pressed, port)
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
        port: Int?,
    ) {
        val keyCode = keyCodeOf(button)
        if (keyCode != null && state.forwardsToCore()) {
            sendKeyToCore(keyCode, port, pressed)
        }
    }

    companion object {
        private const val EXTRA_ROM_PATH = "rom_path"
        private const val EXTRA_DISC_PATHS = "disc_paths"
        private const val EXTRA_DISC_URIS = "disc_uris"
        private const val EXTRA_DISC_NAMES = "disc_names"
        private const val EXTRA_CORE = "core"
        private const val EXTRA_SYSTEM = "system"
        private const val EXTRA_GAME_NAME = "game_name"
        private const val EXTRA_GAME_TITLE = "game_title"
        private const val EXTRA_GAME_KEY = "game_key"
        private const val EXTRA_ROM_NAME = "rom_name"
        private const val EXTRA_FROM_AUTOSAVE = "from_autosave"

        // The game process outlives a finishing screen when a new one already started in it.
        private val liveScreens = AtomicInteger()

        fun intent(
            context: Context,
            rom: RomResolution.Prepared,
            saveBaseName: String,
            gameTitle: String,
            gameKey: String?,
            romName: String,
        ): Intent =
            Intent(context, GameActivity::class.java)
                .putExtra(EXTRA_GAME_KEY, gameKey)
                .putExtra(EXTRA_ROM_NAME, romName)
                .putExtra(EXTRA_ROM_PATH, rom.file.absolutePath)
                .putExtra(EXTRA_CORE, rom.core.name)
                .putExtra(EXTRA_SYSTEM, rom.system)
                .putExtra(EXTRA_GAME_NAME, saveBaseName)
                .putExtra(EXTRA_GAME_TITLE, gameTitle)

        /** Starts a disc game read in place: [EXTRA_ROM_PATH] holds the virtual path of its first file, the files are read from their documents. */
        fun discIntent(
            context: Context,
            disc: RomResolution.Disc,
            saveBaseName: String,
            gameTitle: String,
            gameKey: String?,
            romName: String,
        ): Intent =
            Intent(context, GameActivity::class.java)
                .putExtra(EXTRA_GAME_KEY, gameKey)
                .putExtra(EXTRA_ROM_NAME, romName)
                .putExtra(EXTRA_ROM_PATH, disc.files.first().virtualPath)
                .putDiscFiles(disc.files)
                .putExtra(EXTRA_DISC_NAMES, disc.discNames.toTypedArray())
                .putExtra(EXTRA_CORE, disc.core.name)
                .putExtra(EXTRA_SYSTEM, disc.system)
                .putExtra(EXTRA_GAME_NAME, saveBaseName)
                .putExtra(EXTRA_GAME_TITLE, gameTitle)

        private fun Intent.putDiscFiles(files: List<DiscFile>): Intent =
            putExtra(EXTRA_DISC_PATHS, files.map { it.virtualPath }.toTypedArray())
                .putExtra(EXTRA_DISC_URIS, files.map { it.documentUri }.toTypedArray())

        /** Starts the crashed game again, from its autosave when there is one. */
        fun restartIntent(
            context: Context,
            marker: CrashMarker,
        ): Intent =
            Intent(context, GameActivity::class.java)
                .putExtra(EXTRA_FROM_AUTOSAVE, true)
                .putExtra(EXTRA_ROM_PATH, marker.romPath)
                .putDiscFiles(marker.discFiles)
                .putExtra(EXTRA_DISC_NAMES, marker.discNames.toTypedArray())
                .putExtra(EXTRA_CORE, marker.core)
                .putExtra(EXTRA_SYSTEM, marker.system)
                .putExtra(EXTRA_GAME_NAME, marker.saveBaseName)
                .putExtra(EXTRA_GAME_TITLE, marker.gameTitle)
                .putExtra(EXTRA_GAME_KEY, marker.gameKey)
                .putExtra(EXTRA_ROM_NAME, marker.romName)
    }
}
