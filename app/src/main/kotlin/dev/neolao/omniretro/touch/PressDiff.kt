package dev.neolao.omniretro.touch

/** What changed between two pressed sets: the buttons to send down and up, and whether a press deserves a vibration. */
data class PadChange(
    val down: Set<PadButton>,
    val up: Set<PadButton>,
    val vibrate: Boolean,
)

/** The D-pad position as a hat: x and y are -1, 0 or 1, up being -1. */
data class DpadAxes(
    val x: Int,
    val y: Int,
)

fun padChange(
    previous: Set<PadButton>,
    current: Set<PadButton>,
): PadChange {
    val down = current - previous
    return PadChange(down = down, up = previous - current, vibrate = down.isNotEmpty())
}

/** What the game must be told, in neutral terms: a button changing state, or the D-pad hat moving. */
sealed interface PadEvent {
    data class ButtonDown(
        val button: PadButton,
    ) : PadEvent

    data class ButtonUp(
        val button: PadButton,
    ) : PadEvent

    data class DpadMoved(
        val axes: DpadAxes,
    ) : PadEvent

    /** The right stick moved: each axis is -1, 0 or 1, up being -1. */
    data class RightStickMoved(
        val axes: DpadAxes,
    ) : PadEvent

    /** An analog stick moved: its axes run from -1 to 1, up being -1; neutral when the finger lifted. */
    data class StickMoved(
        val side: StickSide,
        val axes: StickAxes,
    ) : PadEvent
}

/**
 * The events that take the game from [previous] to [current]: releases first, then presses, then the D-pad when
 * one of its axes changed, then the right stick likewise. Directions travel only as [PadEvent.DpadMoved] and
 * [PadEvent.RightStickMoved].
 */
fun padEvents(
    previous: Set<PadButton>,
    current: Set<PadButton>,
): List<PadEvent> {
    val change = padChange(previous, current)
    val events = mutableListOf<PadEvent>()
    for (button in change.up.filterNot(::isDirection)) {
        events += PadEvent.ButtonUp(button)
    }
    for (button in change.down.filterNot(::isDirection)) {
        events += PadEvent.ButtonDown(button)
    }
    if (dpadAxes(previous) != dpadAxes(current)) {
        events += PadEvent.DpadMoved(dpadAxes(current))
    }
    if (rightStickAxes(previous) != rightStickAxes(current)) {
        events += PadEvent.RightStickMoved(rightStickAxes(current))
    }
    return events
}

private val DIRECTIONS =
    setOf(
        PadButton.Up,
        PadButton.Down,
        PadButton.Left,
        PadButton.Right,
        PadButton.RightStickUp,
        PadButton.RightStickDown,
        PadButton.RightStickLeft,
        PadButton.RightStickRight,
    )

private fun isDirection(button: PadButton): Boolean = button in DIRECTIONS

fun dpadAxes(pressed: Set<PadButton>): DpadAxes {
    val x = axis(PadButton.Right in pressed, PadButton.Left in pressed)
    val y = axis(PadButton.Down in pressed, PadButton.Up in pressed)
    return DpadAxes(x, y)
}

fun rightStickAxes(pressed: Set<PadButton>): DpadAxes {
    val x = axis(PadButton.RightStickRight in pressed, PadButton.RightStickLeft in pressed)
    val y = axis(PadButton.RightStickDown in pressed, PadButton.RightStickUp in pressed)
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
