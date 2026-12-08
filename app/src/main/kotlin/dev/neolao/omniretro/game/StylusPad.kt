package dev.neolao.omniretro.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import dev.neolao.omniretro.touch.Finger
import dev.neolao.omniretro.touch.Point
import dev.neolao.omniretro.touch.Rect
import dev.neolao.omniretro.touch.StylusEvent
import dev.neolao.omniretro.touch.StylusTracker
import dev.neolao.omniretro.touch.fingerOf

/** The finger of this change in dp; [onControl] is asked only when it just went down. */
internal fun PointerInputChange.toFinger(
    density: Float,
    onControl: (Point) -> Boolean,
): Finger = fingerOf(id.value, position.x, position.y, density, pressed, previousPressed, onControl)

/**
 * Stands over the game picture when no touch controls are drawn, so a Nintendo DS game gets touches on its
 * [lowerScreen] (in dp) only, sent to [onStylus].
 */
@Composable
fun StylusPad(
    lowerScreen: Rect?,
    onStylus: (StylusEvent) -> Unit,
) {
    val density = LocalDensity.current.density
    val latestLowerScreen by rememberUpdatedState(lowerScreen)
    val latestOnStylus by rememberUpdatedState(onStylus)
    val stylus = remember { StylusTracker() }
    DisposableEffect(stylus) {
        onDispose { stylus.cancel()?.let { latestOnStylus(it) } }
    }
    Box(
        Modifier.fillMaxSize().pointerInput(stylus) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    val fingers = event.changes.map { it.toFinger(density) { false } }
                    stylus.update(fingers, latestLowerScreen)?.let { latestOnStylus(it) }
                }
            }
        },
    )
}
