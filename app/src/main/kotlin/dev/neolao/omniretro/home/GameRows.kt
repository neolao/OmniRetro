package dev.neolao.omniretro.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.cover.coverUrl
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.ui.GameCover
import dev.neolao.omniretro.ui.ROW_MIN_HEIGHT
import dev.neolao.omniretro.ui.focusRing

private val ROW_COVER = 48.dp
private val STAR_SCRIM = 32.dp

/**
 * The favorite toggle of a game: a 48 dp touch target of its own, apart from the card or row it sits on. Over a cover
 * ([onCover]) the star sits on a round scrim so it reads on any art.
 */
@Composable
fun FavoriteStar(
    favorite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    onCover: Boolean = false,
) {
    val label = if (favorite) R.string.library_remove_favorite else R.string.library_add_favorite
    val icon = if (favorite) R.drawable.ic_star else R.drawable.ic_star_border
    IconToggleButton(
        checked = favorite,
        onCheckedChange = { onToggle() },
        modifier = modifier.focusRing(CircleShape),
    ) {
        if (onCover) {
            Box(
                Modifier.size(STAR_SCRIM).background(MaterialTheme.colorScheme.scrim, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(icon), contentDescription = stringResource(label), tint = Color.White)
            }
        } else {
            Icon(painterResource(icon), contentDescription = stringResource(label))
        }
    }
}

/** Tap launches the game, long press opens its menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.gameClick(
    game: Game,
    ui: GameUi,
): Modifier = combinedClickable(onClick = { ui.onLaunch(game) }, onLongClick = { ui.onMenu(game, MenuOpener.Touch) })

/**
 * The game menu as a TalkBack custom action, for users who cannot long press, as the Y or MENU key of a gamepad or
 * remote, and as a hold on OK. It reads keys before [gameClick] does, so that a hold is not also a launch.
 */
@Composable
fun Modifier.gameMenuAction(
    game: Game,
    ui: GameUi,
): Modifier {
    val label = stringResource(R.string.game_menu_action)
    val okHold = remember { OkHold() }
    return onPreviewKeyEvent { event ->
        val keyCode = event.key.nativeKeyCode
        val isDown = event.type == KeyEventType.KeyDown
        val okAction = okHold.onKey(keyCode, isDown, event.nativeKeyEvent.repeatCount)
        val opensWithKey = event.type == KeyEventType.KeyUp && opensGameMenu(keyCode)
        if (opensWithKey) {
            ui.onMenu(game, MenuOpener.Key)
        }
        if (okAction == OkKeyAction.ConsumeAndOpenMenu) {
            ui.onMenu(game, MenuOpener.HoldOk)
        }
        opensWithKey || okAction != OkKeyAction.Pass
    }.semantics {
        customActions =
            listOf(
                CustomAccessibilityAction(label) {
                    ui.onMenu(game, MenuOpener.Touch)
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
            .focusRing(MaterialTheme.shapes.small)
            .gameMenuAction(game, ui)
            .gameClick(game, ui)
            .heightIn(min = ROW_MIN_HEIGHT)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GameCover(
            game.title,
            game.coverUrl(),
            ui.download,
            ui.missing,
            MaterialTheme.shapes.small,
            ui.keptCoverOf(game),
            ui.onMissingCoverOf(game),
            Modifier.size(ROW_COVER),
        )
        Text(
            game.title,
            Modifier.weight(1f).padding(horizontal = 12.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        FavoriteStar(ui.isFavorite(game), { ui.onToggleFavorite(game) })
    }
}
