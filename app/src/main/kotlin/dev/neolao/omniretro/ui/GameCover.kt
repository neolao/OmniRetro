package dev.neolao.omniretro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.network.HttpException
import coil.request.ImageRequest
import dev.neolao.omniretro.cover.CustomCover
import dev.neolao.omniretro.cover.MissingCovers
import dev.neolao.omniretro.cover.coverHue
import dev.neolao.omniretro.cover.coverInitials
import dev.neolao.omniretro.cover.coverUrl

private const val NOT_FOUND = 404

/** The width over the height of a cover. */
const val COVER_RATIO = 3f / 4f

private const val PLACEHOLDER_SATURATION = 0.5f
private const val PLACEHOLDER_VALUE = 0.55f

/**
 * The box art of a game over its placeholder (initials on a colour of its title). A [custom] cover, the player's own
 * file, is shown whatever [download] says. Otherwise the art is fetched only when [download] is on and not already
 * known missing; a failed fetch leaves the placeholder. It is clipped to [shape] with a
 * 1 dp outline. The row title labels it.
 */
@Composable
fun GameCover(
    system: String,
    title: String,
    download: Boolean,
    missing: MissingCovers,
    shape: Shape,
    custom: CustomCover?,
    modifier: Modifier = Modifier,
) {
    val color = remember(title) { Color.hsv(coverHue(title).toFloat(), PLACEHOLDER_SATURATION, PLACEHOLDER_VALUE) }
    val initials = remember(title) { coverInitials(title) }
    val url = remember(system, title) { coverUrl(system, title) }
    val frame = MaterialTheme.colorScheme.outlineVariant
    Box(
        modifier.clip(shape).background(color).border(1.dp, frame, shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(initials, color = Color.White)
        if (custom != null) {
            val context = LocalContext.current
            // A replaced cover keeps its file name: its change is in the cache key, so it is read again.
            val request =
                remember(custom) {
                    ImageRequest
                        .Builder(context)
                        .data(custom.file)
                        .memoryCacheKey("${custom.file.path}:${custom.changedAt}")
                        .build()
                }
            AsyncImage(
                model = request,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
            )
        } else if (download && url != null && url !in missing) {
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
