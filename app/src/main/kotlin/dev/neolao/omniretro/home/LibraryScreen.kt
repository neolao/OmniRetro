package dev.neolao.omniretro.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.cover.CoverSearch
import dev.neolao.omniretro.cover.KeptCovers
import dev.neolao.omniretro.cover.MissingCovers
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.library.GameKey
import dev.neolao.omniretro.library.GameRecords
import dev.neolao.omniretro.library.LibraryState
import dev.neolao.omniretro.library.key
import dev.neolao.omniretro.settings.Settings
import dev.neolao.omniretro.settings.SettingsScreen
import dev.neolao.omniretro.settings.ThemeChoice
import dev.neolao.omniretro.settings.rememberIsSystemPickerAvailable
import dev.neolao.omniretro.sync.SaveSync
import dev.neolao.omniretro.ui.FOCUS_RING_ROOM
import dev.neolao.omniretro.ui.FitText
import dev.neolao.omniretro.ui.focusRing
import dev.neolao.omniretro.ui.rememberIsTelevision
import dev.neolao.omniretro.update.UpdateState
import kotlinx.coroutines.flow.Flow

private fun LibraryTab.label(): Int =
    when (this) {
        LibraryTab.Home -> R.string.library_tab_home
        LibraryTab.Systems -> R.string.library_tab_systems
        LibraryTab.Search -> R.string.library_tab_search
        LibraryTab.Settings -> R.string.settings
    }

private fun LibraryTab.icon(): ImageVector =
    when (this) {
        LibraryTab.Home -> Icons.Rounded.Home
        LibraryTab.Systems -> Icons.AutoMirrored.Rounded.List
        LibraryTab.Search -> Icons.Rounded.Search
        LibraryTab.Settings -> Icons.Rounded.Settings
    }

/** The four tabs of the library, L1 and R1 switch them. Back leaves a system's games, then any other tab for Home, then the app. */
@Composable
fun LibraryScreen(
    state: LibraryState,
    records: GameRecords,
    message: String?,
    missing: MissingCovers,
    onOpenRom: () -> Unit,
    onLaunch: (Game) -> Unit,
    onToggleFavorite: (Game) -> Unit,
    onAddToHome: (Game) -> Unit,
    states: GameStatesSource,
    covers: KeptCovers,
    fetchedCovers: KeptCovers,
    coverSearch: CoverSearch,
    onFetchCover: (GameKey) -> Unit,
    backups: GameBackupsSource,
    saveFolderVersion: Int,
    onChooseSaveFolder: () -> Unit,
    theme: ThemeChoice,
    onThemeChange: (ThemeChoice) -> Unit,
    updateState: UpdateState,
    /** Null in a build that never looks for updates. */
    onCheckUpdates: (() -> Unit)?,
    /** L1/R1 steps pressed while nothing on the screen had focus (right after launch), which the screen never sees. */
    unfocusedTabSteps: Flow<Int>,
    saveSync: SaveSync?,
) {
    var tab by rememberSaveable { mutableStateOf(LibraryTab.Home) }
    var system by rememberSaveable { mutableStateOf<String?>(null) }
    var systemReturn by rememberSaveable { mutableStateOf<String?>(null) }
    val systemsList = rememberLazyListState()
    // The one place a system's games are left, by the header's Back or the system Back.
    val leaveSystem = {
        systemReturn = system
        system = null
    }
    var query by rememberSaveable { mutableStateOf("") }
    val settings = Settings(LocalContext.current)
    // Read again after each tab change: the Settings tab may have switched the covers.
    val download = remember(tab) { settings.downloadCovers }
    val fetchCover =
        remember(tab) {
            if (settings.automaticScreenScraperAccess() == null) {
                null
            } else {
                onFetchCover
            }
        }
    val canSearchCover = remember(tab) { settings.searchScreenScraperAccess() != null }
    val television = rememberIsTelevision()
    val pickerAvailable = rememberIsSystemPickerAvailable()
    var openRom: (() -> Unit)? = null
    if (pickerAvailable) {
        openRom = onOpenRom
    }
    var openedMenu by remember { mutableStateOf<OpenedMenu?>(null) }
    var statesGame by remember { mutableStateOf<Game?>(null) }
    var backupsGame by remember { mutableStateOf<Game?>(null) }
    var coverSearchGame by remember { mutableStateOf<Game?>(null) }
    val configShare = rememberConfigShare(state.games)
    val coverPicker = rememberCoverPicker(covers)
    val customCovers by covers.byGame.collectAsState()
    val fetched by fetchedCovers.byGame.collectAsState()
    val ui =
        GameUi(
            records.favorites,
            download,
            missing,
            customCovers,
            fetched,
            fetchCover,
            onLaunch,
            onToggleFavorite,
        ) { game, opener ->
            openedMenu = OpenedMenu(game, opener)
        }
    val openedStates = statesGame
    if (openedStates != null) {
        SaveStatesScreen(openedStates, states, saveFolderVersion, onChooseSaveFolder) { statesGame = null }
        return
    }
    val openedCoverSearch = coverSearchGame
    if (openedCoverSearch != null) {
        CoverSearchScreen(openedCoverSearch, coverSearch, covers) { coverSearchGame = null }
        return
    }
    val openedBackups = backupsGame
    if (openedBackups != null) {
        SaveBackupsScreen(openedBackups, backups, saveFolderVersion, onChooseSaveFolder) { backupsGame = null }
        return
    }
    BackHandler(enabled = tab != LibraryTab.Home) {
        if (tab == LibraryTab.Systems && system != null) {
            leaveSystem()
        } else {
            tab = LibraryTab.Home
        }
    }
    openedMenu?.let { menu ->
        val game = menu.game
        val close = { openedMenu = null }
        var addToHome: (() -> Unit)? = null
        if (canPinShortcut(LocalContext.current) && !television) {
            addToHome = { onAddToHome(game) }
        }
        var exportConfig: (() -> Unit)? = null
        var importConfig: (() -> Unit)? = null
        if (pickerAvailable) {
            exportConfig = { configShare.export(game) }
            importConfig = { configShare.import(game) }
        }
        var searchCover: (() -> Unit)? = null
        if (canSearchCover) {
            searchCover = { coverSearchGame = game }
        }
        var chooseCover: (() -> Unit)? = null
        if (pickerAvailable) {
            chooseCover = { coverPicker.choose(game) }
        }
        var removeCover: (() -> Unit)? = null
        if (customCovers[game.key] != null) {
            removeCover = { coverPicker.remove(game) }
        }
        val actions =
            GameMenuActions(
                onPlay = { onLaunch(game) },
                onToggleFavorite = { onToggleFavorite(game) },
                onSaveStates = { statesGame = game },
                onRestoreSave = { backupsGame = game },
                onExportConfig = exportConfig,
                onImportConfig = importConfig,
                onSearchCover = searchCover,
                onChooseCover = chooseCover,
                onRemoveCover = removeCover,
                onAddToHome = addToHome,
                onDismiss = close,
            )
        GameMenu(game, ui.isFavorite(game), menu.opener, actions)
    }
    val contentFocus = remember { FocusRequester() }
    var contentFocusRequested by remember { mutableStateOf(false) }
    val stepTab = { step: Int ->
        tab = tabAfter(tab, step)
        contentFocusRequested = true
    }
    LaunchedEffect(unfocusedTabSteps) {
        unfocusedTabSteps.collect(stepTab)
    }
    LaunchedEffect(tab, contentFocusRequested) {
        if (contentFocusRequested) {
            contentFocusRequested = false
            contentFocus.requestFocus()
        }
    }
    val form = navFormFor(LocalConfiguration.current.screenWidthDp)
    val selectTab = { entry: LibraryTab -> tab = entry }
    Scaffold(
        modifier =
            Modifier.onPreviewKeyEvent { event ->
                val step = tabStepFor(event.key.nativeKeyCode)
                val switches = event.type == KeyEventType.KeyDown && step != 0
                if (switches) {
                    stepTab(step)
                }
                switches
            },
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (form == NavForm.BOTTOM_BAR) {
                NavigationBar {
                    for (entry in LibraryTab.entries) {
                        NavigationBarItem(
                            selected = tab == entry,
                            onClick = { selectTab(entry) },
                            icon = { Icon(entry.icon(), contentDescription = null) },
                            label = { FitText(stringResource(entry.label())) },
                            modifier = Modifier.padding(FOCUS_RING_ROOM).focusRing(MaterialTheme.shapes.large),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Row(Modifier.padding(padding)) {
            if (form == NavForm.RAIL) {
                NavigationRail(windowInsets = WindowInsets(0)) {
                    for (entry in LibraryTab.entries) {
                        NavigationRailItem(
                            selected = tab == entry,
                            onClick = { selectTab(entry) },
                            icon = { Icon(entry.icon(), contentDescription = null) },
                            label = { FitText(stringResource(entry.label())) },
                            modifier = Modifier.padding(FOCUS_RING_ROOM).focusRing(MaterialTheme.shapes.large),
                        )
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                if (message != null) {
                    Text(message, Modifier.padding(horizontal = 16.dp))
                }
                Box(Modifier.weight(1f).focusRequester(contentFocus).focusGroup()) {
                    when (tab) {
                        LibraryTab.Home -> HomeTab(state, records, ui, openRom) { tab = LibraryTab.Settings }
                        LibraryTab.Systems ->
                            SystemsTab(
                                state,
                                system,
                                systemReturn,
                                systemsList,
                                ui,
                                onSystemChange = { if (it == null) leaveSystem() else system = it },
                                onReturnHandled = { systemReturn = null },
                            )
                        LibraryTab.Search -> SearchTab(state, query, ui) { query = it }
                        LibraryTab.Settings ->
                            SettingsScreen(theme, onThemeChange, updateState, onCheckUpdates, saveSync)
                    }
                }
            }
        }
    }
}
