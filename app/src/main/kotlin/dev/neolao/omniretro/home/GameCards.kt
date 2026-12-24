package dev.neolao.omniretro.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.cover.coverUrl
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.ui.COVER_RATIO
import dev.neolao.omniretro.ui.FOCUS_RING_ROOM
import dev.neolao.omniretro.ui.GameCover
import dev.neolao.omniretro.ui.focusRing
import dev.neolao.omniretro.ui.systemName

/** A titled horizontal row of game cards: 3:4 cover, title, system. */
@Composable
fun GameCardRow(
    title: String,
    games: List<Game>,
    ui: GameUi,
) {
    val configuration = LocalConfiguration.current
    val cardWidth = cardWidthFor(configuration.screenWidthDp, configuration.screenHeightDp).dp
    Text(
        title,
        Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
        style = MaterialTheme.typography.titleMedium,
    )
    // The padding keeps the first card whole and leaves room to the focus ring, which is drawn outside the card.
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = FOCUS_RING_ROOM),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(games, key = { "${it.folderId}/${it.path}" }) { game ->
            Box(Modifier.width(cardWidth)) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .focusRing(MaterialTheme.shapes.medium)
                        .gameMenuAction(game, ui)
                        .gameClick(game, ui),
                ) {
                    GameCover(
                        game.title,
                        game.coverUrl(),
                        ui.download,
                        ui.missing,
                        MaterialTheme.shapes.medium,
                        ui.keptCoverOf(game),
                        ui.onMissingCoverOf(game),
                        Modifier.fillMaxWidth().aspectRatio(COVER_RATIO),
                    )
                    Text(
                        game.title,
                        Modifier.padding(top = CARD_TEXT_GAP_DP.dp),
                        maxLines = CARD_TITLE_LINES,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        systemName(game.system),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                FavoriteStar(
                    ui.isFavorite(game),
                    { ui.onToggleFavorite(game) },
                    Modifier.align(Alignment.TopEnd),
                    onCover = true,
                )
            }
        }
    }
}
