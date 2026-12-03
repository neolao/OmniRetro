package dev.neolao.omniretro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import coil.network.HttpException
import dev.neolao.omniretro.cover.MissingCovers
import dev.neolao.omniretro.cover.coverHue
import dev.neolao.omniretro.cover.coverInitials
import dev.neolao.omniretro.cover.coverUrl

private const val NOT_FOUND = 404
private const val PLACEHOLDER_SATURATION = 0.5f
private const val PLACEHOLDER_VALUE = 0.55f

/**
 * The box art of a game over its placeholder (initials on a colour of its title). The art is fetched only when
 * [download] is on and not already known missing; a failed fetch leaves the placeholder. The row title labels it.
 */
@Composable
fun GameCover(
    system: String,
    title: String,
    download: Boolean,
    missing: MissingCovers,
    modifier: Modifier = Modifier,
) {
    val color = remember(title) { Color.hsv(coverHue(title).toFloat(), PLACEHOLDER_SATURATION, PLACEHOLDER_VALUE) }
    val initials = remember(title) { coverInitials(title) }
    val url = remember(system, title) { coverUrl(system, title) }
    Box(modifier.background(color), contentAlignment = Alignment.Center) {
        Text(initials, color = Color.White)
        if (download && url != null && url !in missing) {
            AsyncImage(
                model = url,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
                onError = {
                    val failure = it.result.throwable
                    if (failure is HttpException && failure.response.code == NOT_FOUND) {
                        missing.add(url)
                    }
                },
            )
        }
    }
}
