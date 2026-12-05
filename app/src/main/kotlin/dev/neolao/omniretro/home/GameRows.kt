package dev.neolao.omniretro.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.ui.GameCover

private val ROW_COVER = 48.dp

/** The favorite toggle of a game: a touch target of its own, apart from the card or row it sits on. */
@Composable
fun FavoriteStar(
    favorite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = if (favorite) R.string.library_remove_favorite else R.string.library_add_favorite
    val icon = if (favorite) R.drawable.ic_star else R.drawable.ic_star_border
    IconToggleButton(checked = favorite, onCheckedChange = { onToggle() }, modifier = modifier) {
        Icon(painterResource(icon), contentDescription = stringResource(label))
    }
}

/** Tap launches the game, long press opens its menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.gameClick(
    game: Game,
    ui: GameUi,
): Modifier = combinedClickable(onClick = { ui.onLaunch(game) }, onLongClick = { ui.onMenu(game) })

/** The game menu as a TalkBack custom action, for users who cannot long press. */
@Composable
fun Modifier.gameMenuAction(
    game: Game,
    ui: GameUi,
): Modifier {
    val label = stringResource(R.string.game_menu_action)
    return semantics {
        customActions =
            listOf(
                CustomAccessibilityAction(label) {
                    ui.onMenu(game)
                    true
                },
            )
    }
}

/** A game as a row: cover, title, star; tapping the row launches it. */
@Composable
fun GameRow(
    game: Game,
    ui: GameUi,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .gameClick(game, ui)
            .gameMenuAction(game, ui)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GameCover(game.system, game.title, ui.download, ui.missing, Modifier.size(ROW_COVER))
        Text(
            game.title,
            Modifier.weight(1f).padding(horizontal = 12.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        FavoriteStar(ui.isFavorite(game), { ui.onToggleFavorite(game) }, Modifier.width(ROW_COVER))
    }
}
