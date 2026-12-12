package dev.neolao.omniretro.game

import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.display.PixelSize
import dev.neolao.omniretro.rom.GameSize
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

sealed interface PausedRedraw {
    /** The new picture is drawn and the game is where it was. */
    data object Redrawn : PausedRedraw

    /** No frame was drawn: the new picture shows when the game resumes. */
    data object NotRedrawn : PausedRedraw

    /** The frame was drawn but the game could not be put back: it is one frame further. */
    data object RestoreFailed : PausedRedraw
}

/**
 * Draws one frame with the new picture settings while the game is paused. [applyDisplay] returns once the new
 * shader and layout are in place. Every drawn frame also steps the core, so the [snapshot] taken before is
 * [restore]d after the frame. [drawFrame] is true when the frame was drawn in time.
 */
suspend fun redrawPaused(
    snapshot: suspend () -> ByteArray?,
    applyDisplay: suspend () -> Unit,
    drawFrame: suspend () -> Boolean,
    restore: suspend (ByteArray) -> Boolean,
): PausedRedraw {
    val before = snapshot()
    applyDisplay()
    if (before == null) {
        return PausedRedraw.NotRedrawn
    }
    val drawn = drawFrame()
    val restored = restore(before)
    if (!drawn) {
        return PausedRedraw.NotRedrawn
    }
    if (!restored) {
        return PausedRedraw.RestoreFailed
    }
    return PausedRedraw.Redrawn
}

/**
 * True when a frame event arrives from [events] after [render] was called and before [timeoutMillis].
 * The events replay their last one to a new collector (a pause only happens after the first frame, so there
 * is always one): it is skipped, or the wait would end before the render.
 */
suspend fun <T> awaitNextFrame(
    events: Flow<T>,
    isFrame: (T) -> Boolean,
    render: () -> Unit,
    timeoutMillis: Long,
): Boolean =
    coroutineScope {
        val arrived =
            async(start = CoroutineStart.UNDISPATCHED) {
                // shortcut: a frame arriving after the timeout steps the game once, upgrade if LibretroDroid offers a draw-only call.
                withTimeoutOrNull(timeoutMillis) {
                    events.drop(1).first { isFrame(it) }
                }
            }
        render()
        arrived.await() != null
    }

/** True when [isTaken], probed every [pollMillis], holds before [timeoutMillis]. */
suspend fun awaitLayout(
    isTaken: () -> Boolean,
    pollMillis: Long,
    timeoutMillis: Long,
): Boolean {
    val taken =
        withTimeoutOrNull(timeoutMillis) {
            while (!isTaken()) {
                delay(pollMillis)
            }
            true
        }
    return taken == true
}

/** The display and game size whose layout the view has been given, with the surface buffer it was given. */
data class AppliedPicture(
    val display: DisplaySettings,
    val gameSize: GameSize,
    val buffer: PixelSize,
) {
    /** True once this is the layout of [wantedDisplay] and [wantedSize] and the surface has the buffer size. */
    fun isTaken(
        wantedDisplay: DisplaySettings,
        wantedSize: GameSize,
        surfaceWidth: Int,
        surfaceHeight: Int,
    ): Boolean =
        display == wantedDisplay &&
            gameSize == wantedSize &&
            surfaceWidth == buffer.width &&
            surfaceHeight == buffer.height
}
