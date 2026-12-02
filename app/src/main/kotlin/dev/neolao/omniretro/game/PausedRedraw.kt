package dev.neolao.omniretro.game

sealed interface PausedRedraw {
    /** The new picture is drawn and the game is where it was. */
    data object Redrawn : PausedRedraw

    /** No frame was drawn: the new picture shows when the game resumes. */
    data object NotRedrawn : PausedRedraw

    /** The frame was drawn but the game could not be put back: it is one frame further. */
    data object RestoreFailed : PausedRedraw
}

/**
 * Draws one frame with the new picture settings while the game is paused. Every drawn frame also steps the
 * core, so the [snapshot] taken before is [restore]d after the frame. [drawFrame] is true when the frame
 * was drawn in time.
 */
suspend fun redrawPaused(
    snapshot: suspend () -> ByteArray?,
    applyShader: () -> Unit,
    drawFrame: suspend () -> Boolean,
    restore: suspend (ByteArray) -> Boolean,
): PausedRedraw {
    val before = snapshot()
    applyShader()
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
