package dev.neolao.omniretro.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.library.Game

/** What the game menu can do; each choice closes the menu, then acts. */
class GameMenuActions(
    val onPlay: () -> Unit,
    val onToggleFavorite: () -> Unit,
    val onSaveStates: () -> Unit,
    val onRestoreSave: () -> Unit,
    val onExportConfig: () -> Unit,
    val onImportConfig: () -> Unit,
    val onDismiss: () -> Unit,
)

/** The menu of a game, opened by a long press: Play, the favorite toggle, Save states, Restore previous save, Export config and Import config. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameMenu(
    game: Game,
    favorite: Boolean,
    actions: GameMenuActions,
) {
    val favoriteLabel = if (favorite) R.string.library_remove_favorite else R.string.library_add_favorite
    ModalBottomSheet(onDismissRequest = actions.onDismiss) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(
                game.title,
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
            )
            MenuEntry(stringResource(R.string.game_menu_play)) {
                actions.onDismiss()
                actions.onPlay()
            }
            MenuEntry(stringResource(favoriteLabel)) {
                actions.onDismiss()
                actions.onToggleFavorite()
            }
            MenuEntry(stringResource(R.string.game_menu_save_states)) {
                actions.onDismiss()
                actions.onSaveStates()
            }
            MenuEntry(stringResource(R.string.game_menu_restore_save)) {
                actions.onDismiss()
                actions.onRestoreSave()
            }
            MenuEntry(stringResource(R.string.game_menu_export_config)) {
                actions.onDismiss()
                actions.onExportConfig()
            }
            MenuEntry(stringResource(R.string.game_menu_import_config)) {
                actions.onDismiss()
                actions.onImportConfig()
            }
        }
    }
}

@Composable
private fun MenuEntry(
    label: String,
    onClick: () -> Unit,
) {
    ListItem(headlineContent = { Text(label) }, modifier = Modifier.clickable(onClick = onClick))
}
