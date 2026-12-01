package dev.neolao.omniretro.touch

/** What changed between two pressed sets: the buttons to send down and up, and whether a press deserves a vibration. */
data class PadChange(val down: Set<PadButton>, val up: Set<PadButton>, val vibrate: Boolean)

/** The D-pad position as a hat: x and y are -1, 0 or 1, up being -1. */
data class DpadAxes(val x: Int, val y: Int)

fun padChange(
    previous: Set<PadButton>,
    current: Set<PadButton>,
): PadChange {
    val down = current - previous
    return PadChange(down = down, up = previous - current, vibrate = down.isNotEmpty())
}

fun dpadAxes(pressed: Set<PadButton>): DpadAxes {
    val x = axis(PadButton.Right in pressed, PadButton.Left in pressed)
    val y = axis(PadButton.Down in pressed, PadButton.Up in pressed)
    return DpadAxes(x, y)
}

private fun axis(
    positive: Boolean,
    negative: Boolean,
): Int {
    if (positive == negative) {
        return 0
    }
    if (positive) {
        return 1
    }
    return -1
}
