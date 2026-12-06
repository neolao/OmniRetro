package dev.neolao.omniretro.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.cover.MissingCovers
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.library.GameRecords
import dev.neolao.omniretro.library.LibraryState
import dev.neolao.omniretro.settings.Settings
import dev.neolao.omniretro.settings.SettingsScreen
import dev.neolao.omniretro.update.UpdateState

private enum class Tab(
    val label: Int,
    val icon: ImageVector,
) {
    Home(R.string.library_tab_home, Icons.Filled.Home),
    Systems(R.string.library_tab_systems, Icons.AutoMirrored.Filled.List),
    Search(R.string.library_tab_search, Icons.Filled.Search),
    Settings(R.string.settings, Icons.Filled.Settings),
}

/** The four tabs of the library. Back leaves a system's games, then any other tab for Home, then the app. */
@Composable
fun LibraryScreen(
    state: LibraryState,
    records: GameRecords,
    message: String?,
    missing: MissingCovers,
    onOpenRom: () -> Unit,
    onLaunch: (Game) -> Unit,
    onToggleFavorite: (Game) -> Unit,
    states: GameStatesSource,
    backups: GameBackupsSource,
    saveFolderVersion: Int,
    onChooseSaveFolder: () -> Unit,
    updateState: UpdateState,
    /** Null in a debug build, which never looks for updates. */
    onCheckUpdates: (() -> Unit)?,
) {
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    var system by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    val settings = Settings(LocalContext.current)
    // Read again after each tab change: the Settings tab may have switched the covers.
    val download = remember(tab) { settings.downloadCovers }
    var menuGame by remember { mutableStateOf<Game?>(null) }
    var statesGame by remember { mutableStateOf<Game?>(null) }
    var backupsGame by remember { mutableStateOf<Game?>(null) }
    val configShare = rememberConfigShare(state.games)
    val ui = GameUi(records.favorites, download, missing, onLaunch, onToggleFavorite) { menuGame = it }
    val openedStates = statesGame
    if (openedStates != null) {
        SaveStatesScreen(openedStates, states, saveFolderVersion, onChooseSaveFolder) { statesGame = null }
        return
    }
    val openedBackups = backupsGame
    if (openedBackups != null) {
        SaveBackupsScreen(openedBackups, backups, saveFolderVersion, onChooseSaveFolder) { backupsGame = null }
        return
    }
    BackHandler(enabled = tab != Tab.Home) {
        if (tab == Tab.Systems && system != null) {
            system = null
        } else {
            tab = Tab.Home
        }
    }
    menuGame?.let { game ->
        val close = { menuGame = null }
        val actions =
            GameMenuActions(
                onPlay = { onLaunch(game) },
                onToggleFavorite = { onToggleFavorite(game) },
                onSaveStates = { statesGame = game },
                onRestoreSave = { backupsGame = game },
                onExportConfig = { configShare.export(game) },
                onImportConfig = { configShare.import(game) },
                onDismiss = close,
            )
        GameMenu(game, ui.isFavorite(game), actions)
    }
    Scaffold(
        bottomBar = {
            NavigationBar {
                for (entry in Tab.entries) {
                    NavigationBarItem(
                        selected = tab == entry,
                        onClick = { tab = entry },
                        icon = { Icon(entry.icon, contentDescription = null) },
                        label = { Text(stringResource(entry.label)) },
                    )
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            if (message != null) {
                Text(message, Modifier.padding(horizontal = 16.dp))
            }
            Box(Modifier.weight(1f)) {
                when (tab) {
                    Tab.Home -> HomeTab(state, records, ui, onOpenRom) { tab = Tab.Settings }
                    Tab.Systems -> SystemsTab(state.games, system, ui) { system = it }
                    Tab.Search -> SearchTab(state.games, query, ui) { query = it }
                    Tab.Settings -> SettingsScreen(updateState, onCheckUpdates)
                }
            }
        }
    }
}
