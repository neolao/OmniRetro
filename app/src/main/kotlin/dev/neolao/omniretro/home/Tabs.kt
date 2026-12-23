package dev.neolao.omniretro.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.library.GameRecords
import dev.neolao.omniretro.library.LibraryState
import dev.neolao.omniretro.library.favoriteGames
import dev.neolao.omniretro.library.gamesOfSystem
import dev.neolao.omniretro.library.recentGames
import dev.neolao.omniretro.library.searchGames
import dev.neolao.omniretro.library.systemGameCounts
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.ListRow
import dev.neolao.omniretro.ui.ScreenHeader
import dev.neolao.omniretro.ui.readingWidth
import dev.neolao.omniretro.ui.startFocus
import dev.neolao.omniretro.ui.systemName

private val LIST_PADDING = PaddingValues(horizontal = 16.dp, vertical = 8.dp)

@Composable
fun HomeTab(
    state: LibraryState,
    records: GameRecords,
    ui: GameUi,
    /** Null when the system has no file picker: the button is then not shown. */
    onOpenRom: (() -> Unit)?,
    onOpenSettings: () -> Unit,
) {
    val recent = remember(records.history, state.games) { recentGames(records.history, state.games) }
    val favorites = remember(records.favorites, state.games) { favoriteGames(records.favorites, state.games) }
    val nothingPlayedOrStarred = recent.isEmpty() && favorites.isEmpty()
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            stringResource(R.string.library_tab_home),
            action =
                onOpenRom?.let { openRom ->
                    {
                        AppButton(ButtonKind.Secondary, openRom) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Text(stringResource(R.string.open_rom), Modifier.padding(start = 8.dp))
                        }
                    }
                },
        )
        Column(Modifier.weight(1f).startFocus(state.games.isEmpty() to state.showEmptyState)) {
            ScanProgress(state)
            if (state.games.isEmpty() && state.showEmptyState) {
                val text = if (state.hasFolders) R.string.library_no_game else R.string.library_no_folder
                Text(stringResource(text), Modifier.padding(16.dp))
                AppButton(ButtonKind.Primary, onOpenSettings, Modifier.padding(horizontal = 16.dp)) {
                    Text(stringResource(R.string.library_open_settings))
                }
            }
            if (nothingPlayedOrStarred) {
                GameList(state.games, ui, Modifier.weight(1f))
                return@Column
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                if (recent.isNotEmpty()) {
                    GameCardRow(stringResource(R.string.library_recent), recent, ui)
                }
                if (favorites.isNotEmpty()) {
                    GameCardRow(stringResource(R.string.library_favorites), favorites, ui)
                }
            }
        }
    }
}

@Composable
private fun ScanProgress(state: LibraryState) {
    AnimatedVisibility(state.scanning) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                stringResource(R.string.library_scanning, state.found),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 4.dp))
        }
    }
}

/** The systems with their game counts; a chosen system shows its games instead. */
@Composable
fun SystemsTab(
    state: LibraryState,
    system: String?,
    /** The system whose games were left last, null once its row took the focus back or on a first visit. */
    returnTo: String?,
    /** Kept by the caller while a system's games are shown: Back finds the list where it was. */
    listState: LazyListState,
    ui: GameUi,
    onSystemChange: (String?) -> Unit,
    onReturnHandled: () -> Unit,
) {
    val games = state.games
    if (system != null) {
        val ofSystem = remember(games, system) { gamesOfSystem(games, system) }
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(systemName(system), onBack = { onSystemChange(null) })
            GameList(ofSystem, ui, Modifier.weight(1f).startFocus())
        }
        return
    }
    val counts = remember(games) { systemGameCounts(games).entries.toList() }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(stringResource(R.string.library_tab_systems))
        ScanProgress(state)
        if (counts.isEmpty()) {
            if (state.showEmptyState) {
                Text(stringResource(R.string.library_no_system), Modifier.padding(16.dp))
            }
            return@Column
        }
        // Back from a system's games, the focus returns once to the row that opened them.
        val returnRow = remember { returnTo }
        var returning by remember { mutableStateOf(returnRow != null) }
        LazyColumn(
            Modifier.readingWidth().weight(1f).startFocus(enabled = returnRow == null),
            state = listState,
            contentPadding = LIST_PADDING,
        ) {
            items(counts, key = { it.key }) { (id, count) ->
                ListRow(
                    systemName(id),
                    modifier =
                        Modifier
                            .startFocus(enabled = returning && id == returnRow)
                            .onFocusChanged { focus ->
                                if (returning && focus.hasFocus) {
                                    onReturnHandled()
                                }
                                returning = returning && !focus.hasFocus
                            },
                    onClick = { onSystemChange(id) },
                    trailing = count.toString(),
                    showChevron = true,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@Composable
fun SearchTab(
    state: LibraryState,
    query: String,
    ui: GameUi,
    onQueryChange: (String) -> Unit,
) {
    val games = state.games
    val results = remember(games, query) { searchGames(games, query) }
    val focusManager = LocalFocusManager.current
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(stringResource(R.string.library_tab_search))
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier =
                Modifier
                    .readingWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    // Up and down leave the field whatever device sent them; the other keys stay with the keyboard.
                    .onPreviewKeyEvent { event -> leaveFieldOnVertical(event, focusManager) },
            placeholder = { Text(stringResource(R.string.library_search_hint)) },
            singleLine = true,
            shape = MaterialTheme.shapes.small,
        )
        ScanProgress(state)
        if (query.isBlank()) {
            Text(stringResource(R.string.library_search_prompt), Modifier.padding(horizontal = 16.dp))
        } else if (results.isEmpty()) {
            if (!state.mayStillFindGames) {
                Text(stringResource(R.string.library_search_no_match), Modifier.padding(horizontal = 16.dp))
            }
        } else {
            GameList(results, ui, Modifier.weight(1f))
        }
    }
}

private fun leaveFieldOnVertical(
    event: KeyEvent,
    focusManager: FocusManager,
): Boolean {
    val direction =
        when (event.key) {
            Key.DirectionUp -> FocusDirection.Up
            Key.DirectionDown -> FocusDirection.Down
            else -> return false
        }
    if (event.type == KeyEventType.KeyDown) {
        focusManager.moveFocus(direction)
    }
    return true
}

@Composable
private fun GameList(
    games: List<Game>,
    ui: GameUi,
    modifier: Modifier,
) {
    LazyColumn(modifier.readingWidth(), contentPadding = LIST_PADDING) {
        items(games, key = { "${it.folderId}/${it.path}" }) { game -> GameRow(game, ui) }
    }
}
