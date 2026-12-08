package dev.neolao.omniretro.touch

/** An app feature a touch button can trigger. */
enum class TouchAction { QuickSave, QuickLoad, FastForward, Rewind, Screen, Menu }

/** What changed between two sets of held action buttons: the actions that went down and those that went up. */
data class ActionChange(
    val pressed: Set<TouchAction>,
    val released: Set<TouchAction>,
)

fun actionChange(
    previous: Set<TouchAction>,
    current: Set<TouchAction>,
): ActionChange = ActionChange(pressed = current - previous, released = previous - current)
