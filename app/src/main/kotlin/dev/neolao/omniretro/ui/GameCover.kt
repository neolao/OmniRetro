package dev.neolao.omniretro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import dev.neolao.omniretro.cover.KeptCover
import dev.neolao.omniretro.cover.LibretroCover
import dev.neolao.omniretro.cover.MissingCovers
import dev.neolao.omniretro.cover.coverHue
import dev.neolao.omniretro.cover.coverInitials
import dev.neolao.omniretro.cover.libretroCoverOf
import dev.neolao.omniretro.cover.possibleAddress

/** The width over the height of a cover. */
const val COVER_RATIO = 3f / 4f

private const val PLACEHOLDER_SATURATION = 0.5f
private const val PLACEHOLDER_VALUE = 0.55f

/**
 * The box art of a game over its placeholder (initials on a colour of its title). A [kept] cover, a file of this
 * device, is shown whatever [download] says. Otherwise the art at [url] is fetched only when [download] is on and not already
 * known missing; a failed fetch leaves the placeholder, and [onMissing] is called when there is no such art at all. It is clipped to [shape] with a
 * 1 dp outline. The row title labels it.
 */
@Composable
fun GameCover(
    title: String,
    url: String?,
    download: Boolean,
    missing: MissingCovers,
    shape: Shape,
    kept: KeptCover?,
    onMissing: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val color = remember(title) { Color.hsv(coverHue(title).toFloat(), PLACEHOLDER_SATURATION, PLACEHOLDER_VALUE) }
    val initials = remember(title) { coverInitials(title) }
    var notFound by remember(url) { mutableStateOf(missing.possibleAddress(url) == null) }
    if (onMissing != null) {
        LaunchedEffect(notFound, kept == null) {
            if (notFound && kept == null) {
                onMissing()
            }
        }
    }
    val frame = MaterialTheme.colorScheme.outlineVariant
    Box(
        modifier.clip(shape).background(color).border(1.dp, frame, shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(initials, color = Color.White)
        if (kept != null) {
            val context = LocalContext.current
            // A replaced cover keeps its file name: its change is in the cache key, so it is read again.
            val request =
                remember(kept) {
                    ImageRequest
                        .Builder(context)
                        .data(kept.file)
                        .memoryCacheKey("${kept.file.path}:${kept.changedAt}")
                        .build()
                }
            AsyncImage(
                model = request,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
            )
        } else if (download && url != null && !notFound) {
            AsyncImage(
                model = url,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
                onError = {
                    val failure = it.result.throwable
                    if (failure is HttpException && libretroCoverOf(failure.response.code) == LibretroCover.Absent) {
                        missing.add(url)
                        notFound = true
                    }
                },
            )
        }
    }
}
