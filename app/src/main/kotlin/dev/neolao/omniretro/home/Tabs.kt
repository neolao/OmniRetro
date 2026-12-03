package dev.neolao.omniretro.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
import dev.neolao.omniretro.ui.systemName

@Composable
fun HomeTab(
    state: LibraryState,
    records: GameRecords,
    message: String?,
    ui: GameUi,
    onOpenRom: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val recent = remember(records.history, state.games) { recentGames(records.history, state.games) }
    val favorites = remember(records.favorites, state.games) { favoriteGames(records.favorites, state.games) }
    val nothingPlayedOrStarred = recent.isEmpty() && favorites.isEmpty()
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        IconButton(onClick = onOpenRom) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.open_rom))
        }
        ScanProgress(state)
        if (message != null) {
            Text(message)
        }
        if (state.games.isEmpty() && state.showEmptyState) {
            val text = if (state.hasFolders) R.string.library_no_game else R.string.library_no_folder
            Text(stringResource(text), Modifier.padding(vertical = 16.dp))
            Button(onClick = onOpenSettings) { Text(stringResource(R.string.library_open_settings)) }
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

@Composable
private fun ScanProgress(state: LibraryState) {
    AnimatedVisibility(state.scanning) {
        Column(Modifier.padding(vertical = 8.dp)) {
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
    games: List<Game>,
    system: String?,
    ui: GameUi,
    onSystemChange: (String?) -> Unit,
) {
    if (system != null) {
        val ofSystem = remember(games, system) { gamesOfSystem(games, system) }
        GameList(ofSystem, ui, Modifier.fillMaxSize().padding(horizontal = 16.dp))
        return
    }
    val counts = remember(games) { systemGameCounts(games).entries.toList() }
    if (counts.isEmpty()) {
        Text(stringResource(R.string.library_no_system), Modifier.padding(16.dp))
        return
    }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        items(counts, key = { it.key }) { (id, count) ->
            Row(
                Modifier.fillMaxWidth().clickable { onSystemChange(id) }.padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(systemName(id))
                Text(count.toString())
            }
        }
    }
}

@Composable
fun SearchTab(
    games: List<Game>,
    query: String,
    ui: GameUi,
    onQueryChange: (String) -> Unit,
) {
    val results = remember(games, query) { searchGames(games, query) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            placeholder = { Text(stringResource(R.string.library_search_hint)) },
            singleLine = true,
        )
        if (query.isBlank()) {
            Text(stringResource(R.string.library_search_prompt))
        } else if (results.isEmpty()) {
            Text(stringResource(R.string.library_search_no_match))
        } else {
            GameList(results, ui, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun GameList(
    games: List<Game>,
    ui: GameUi,
    modifier: Modifier,
) {
    LazyColumn(modifier) {
        items(games, key = { "${it.folderId}/${it.path}" }) { game -> GameRow(game, ui) }
    }
}
