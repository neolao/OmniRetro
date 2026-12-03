package dev.neolao.omniretro.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.ui.GameCover

private val CARD_WIDTH = 120.dp

/** A titled horizontal row of game cards. */
@Composable
fun GameCardRow(
    title: String,
    games: List<Game>,
    ui: GameUi,
) {
    Text(title, Modifier.padding(top = 16.dp, bottom = 8.dp), style = MaterialTheme.typography.titleMedium)
    LazyRow {
        items(games, key = { "${it.folderId}/${it.path}" }) { game ->
            Column(Modifier.width(CARD_WIDTH).padding(end = 12.dp)) {
                Box {
                    GameCover(
                        game.system,
                        game.title,
                        ui.download,
                        ui.missing,
                        Modifier.fillMaxWidth().aspectRatio(1f).clickable { ui.onLaunch(game) },
                    )
                    FavoriteStar(ui.isFavorite(game), { ui.onToggleFavorite(game) }, Modifier.align(Alignment.TopEnd))
                }
                Text(
                    game.title,
                    Modifier.clickable { ui.onLaunch(game) },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
