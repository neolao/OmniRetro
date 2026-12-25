package dev.neolao.omniretro.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.ui.MIN_TOUCH_TARGET
import dev.neolao.omniretro.ui.focusRing

/** What the game menu can do; each choice closes the menu, then acts. */
class GameMenuActions(
    val onPlay: () -> Unit,
    val onToggleFavorite: () -> Unit,
    val onSaveStates: () -> Unit,
    val onRestoreSave: () -> Unit,
    /** Null where the system folder picker is missing: it stands in for the file pickers and the share sheet, so the entry is not shown. */
    val onExportConfig: (() -> Unit)?,
    val onImportConfig: (() -> Unit)?,
    /** Null when covers from ScreenScraper are not wanted: the entry is then not shown. */
    val onSearchCover: (() -> Unit)?,
    /** Null where the file picker is missing; the entry reads "Change" when [onRemoveCover] shows a cover is set. */
    val onChooseCover: (() -> Unit)?,
    /** Null when no custom cover is set. */
    val onRemoveCover: (() -> Unit)?,
    /** Null when the launcher cannot pin a shortcut: the entry is then not shown. */
    val onAddToHome: (() -> Unit)?,
    val onDismiss: () -> Unit,
)

/**
 * The menu of a game; when a key was the [opener], focus starts on Play, after a long press it is left alone. After a
 * hold on OK the menu ignores the OK repeats and the release of that hold, so Play is not pressed by them.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameMenu(
    game: Game,
    favorite: Boolean,
    opener: MenuOpener,
    actions: GameMenuActions,
) {
    val firstEntry = remember { FocusRequester() }
    val releaseGuard = remember { OkReleaseGuard() }
    LaunchedEffect(Unit) {
        if (opener != MenuOpener.Touch) {
            firstEntry.requestFocus()
        }
    }
    val favoriteLabel = if (favorite) R.string.library_remove_favorite else R.string.library_add_favorite
    // Fully open at once: half open, a remote reaches entries that are off the screen.
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = actions.onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
                .onPreviewKeyEvent { event -> swallowsHeldOk(opener, releaseGuard, event) },
        ) {
            Text(
                game.title,
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
            )
            MenuEntry(stringResource(R.string.game_menu_play), Modifier.focusRequester(firstEntry)) {
                actions.onDismiss()
                actions.onPlay()
            }
            MenuEntry(stringResource(favoriteLabel)) {
                actions.onDismiss()
                actions.onToggleFavorite()
            }
            actions.onAddToHome?.let { addToHome ->
                MenuEntry(stringResource(R.string.game_menu_add_to_home)) {
                    actions.onDismiss()
                    addToHome()
                }
            }
            MenuEntry(stringResource(R.string.game_menu_save_states)) {
                actions.onDismiss()
                actions.onSaveStates()
            }
            MenuEntry(stringResource(R.string.game_menu_restore_save)) {
                actions.onDismiss()
                actions.onRestoreSave()
            }
            actions.onExportConfig?.let { exportConfig ->
                MenuEntry(stringResource(R.string.game_menu_export_config)) {
                    actions.onDismiss()
                    exportConfig()
                }
            }
            actions.onImportConfig?.let { importConfig ->
                MenuEntry(stringResource(R.string.game_menu_import_config)) {
                    actions.onDismiss()
                    importConfig()
                }
            }
            actions.onSearchCover?.let { searchCover ->
                MenuEntry(stringResource(R.string.cover_search_title)) {
                    actions.onDismiss()
                    searchCover()
                }
            }
            actions.onChooseCover?.let { chooseCover ->
                var label = R.string.game_menu_choose_cover
                if (actions.onRemoveCover != null) {
                    label = R.string.game_menu_change_cover
                }
                MenuEntry(stringResource(label)) {
                    actions.onDismiss()
                    chooseCover()
                }
            }
            actions.onRemoveCover?.let { removeCover ->
                MenuEntry(stringResource(R.string.game_menu_remove_cover)) {
                    actions.onDismiss()
                    removeCover()
                }
            }
        }
    }
}

@Composable
private fun MenuEntry(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(label) },
        modifier =
            modifier
                .padding(horizontal = 8.dp)
                .focusRing(MaterialTheme.shapes.small)
                .clickable(onClick = onClick)
                .heightIn(min = MIN_TOUCH_TARGET),
    )
}

private fun swallowsHeldOk(
    opener: MenuOpener,
    guard: OkReleaseGuard,
    event: KeyEvent,
): Boolean {
    if (opener != MenuOpener.HoldOk) {
        return false
    }
    return guard.swallows(event.key.nativeKeyCode, event.type == KeyEventType.KeyDown, event.nativeKeyEvent.repeatCount)
}
