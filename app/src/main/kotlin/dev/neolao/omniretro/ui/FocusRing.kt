package dev.neolao.omniretro.ui

import android.provider.Settings
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val RING_WIDTH = 3.dp
private val RING_OFFSET = 2.dp
private val HALO_WIDTH = 4.dp

/** Room a parent keeps around a focusable item: the ring offset, the ring and the halo, so none is clipped. */
val FOCUS_RING_ROOM = RING_OFFSET + RING_WIDTH + HALO_WIDTH

private const val FOCUS_SCALE = 1.04f
private const val FOCUS_MILLIS = 120

/** The size factor of a focused element: none when the system animations are off. */
fun focusScale(animationsOn: Boolean): Float {
    if (animationsOn) {
        return FOCUS_SCALE
    }
    return 1f
}

/** Whether the system animator duration scale leaves animations on (0 turns them off). */
fun animationsEnabled(durationScale: Float): Boolean = durationScale > 0f

/**
 * The one focus treatment: while the element or one of its children has focus, a ring with a halo outside follows
 * [shape] and the element grows a little. Put it before `clickable`, `selectable` or `toggleable` in the chain, so it
 * observes their focus; it adds no focus target and does not change clicks. The ring and halo are drawn outside the
 * bounds, the ring up to 5 dp and the halo up to [FOCUS_RING_ROOM] from the element before it grows: parents keep at
 * least that much unclipped padding around a focusable item so both show whole.
 */
fun Modifier.focusRing(shape: Shape): Modifier =
    composed {
        val colors = LocalExtraColors.current
        val context = LocalContext.current
        val animationsOn =
            remember(context) {
                val durationScale =
                    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
                animationsEnabled(durationScale)
            }
        var focused by remember { mutableStateOf(false) }
        var target = 1f
        if (focused) {
            target = focusScale(animationsOn)
        }
        val scale by animateFloatAsState(target, tween(FOCUS_MILLIS, easing = LinearOutSlowInEasing), label = "focus")
        Modifier
            .onFocusChanged { focused = it.hasFocus }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }.drawBehind {
                if (focused) {
                    // Each stroke is centred on a path pushed outward by its own offset plus half its width.
                    val ringShift = (RING_OFFSET + RING_WIDTH / 2).toPx()
                    val haloShift = (RING_OFFSET + RING_WIDTH + HALO_WIDTH / 2).toPx()
                    outlineAt(shape, haloShift, colors.focusHalo, Stroke(HALO_WIDTH.toPx()))
                    outlineAt(shape, ringShift, colors.focus, Stroke(RING_WIDTH.toPx()))
                }
            }
    }

private fun DrawScope.outlineAt(
    shape: Shape,
    shift: Float,
    color: Color,
    stroke: Stroke,
) {
    val grown = Size(size.width + 2 * shift, size.height + 2 * shift)
    val outline = shape.createOutline(grown, layoutDirection, this)
    translate(-shift, -shift) {
        drawOutline(outline, color, style = stroke)
    }
}
