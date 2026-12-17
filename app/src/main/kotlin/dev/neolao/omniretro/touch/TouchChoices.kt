package dev.neolao.omniretro.touch

/**
 * The actions a player can add as a button: the states ones need a core with states, rewind needs rewind on, the
 * screen switch needs a Nintendo DS game drawing one screen ([oneScreen]).
 */
fun availableActions(
    statesSupported: Boolean,
    rewindEnabled: Boolean,
    oneScreen: Boolean,
): List<TouchAction> =
    TouchAction.entries.filter {
        when (it) {
            TouchAction.QuickSave, TouchAction.QuickLoad -> statesSupported
            TouchAction.Rewind -> rewindEnabled
            TouchAction.Screen -> oneScreen
            TouchAction.FastForward, TouchAction.Menu -> true
        }
    }

/** Whether [checked] buttons make a combination. */
fun isCombo(checked: Set<PadButton>): Boolean = checked.size >= 2

/** The text on a combination button: its buttons in PadButton order (A, B, X, Y, L, R, L2, R2, Start, Select), Start and Select shortened to fit the circle. */
fun comboLabel(
    buttons: Set<PadButton>,
    system: String,
): String =
    buttons.sorted().joinToString("+") {
        when (it) {
            PadButton.Start -> "ST"
            PadButton.Select -> "SE"
            else -> buttonLabel(system, it)
        }
    }

/** The short text or symbol on an action button; [quickSave] and [quickLoad] are the texts of the two states ones. */
fun actionLabel(
    action: TouchAction,
    quickSave: String,
    quickLoad: String,
): String =
    when (action) {
        TouchAction.QuickSave -> quickSave
        TouchAction.QuickLoad -> quickLoad
        TouchAction.FastForward -> "▶▶"
        TouchAction.Rewind -> "◀◀"
        TouchAction.Screen -> "▭"
        TouchAction.Menu -> "☰"
    }
