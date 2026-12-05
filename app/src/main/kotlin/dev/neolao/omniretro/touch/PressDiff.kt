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
}

/**
 * The events that take the game from [previous] to [current]: releases first, then presses, then the D-pad when
 * one of its axes changed. Directions travel only as [PadEvent.DpadMoved].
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
    return events
}

private fun isDirection(button: PadButton): Boolean =
    button == PadButton.Up || button == PadButton.Down || button == PadButton.Left || button == PadButton.Right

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
