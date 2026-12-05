package dev.neolao.omniretro.touch

/** The actions a player can add as a button: the states ones need a core with states, rewind needs rewind on. */
fun availableActions(
    statesSupported: Boolean,
    rewindEnabled: Boolean,
): List<TouchAction> =
    TouchAction.entries.filter {
        when (it) {
            TouchAction.QuickSave, TouchAction.QuickLoad -> statesSupported
            TouchAction.Rewind -> rewindEnabled
            TouchAction.FastForward, TouchAction.Menu -> true
        }
    }

/** Whether [checked] buttons make a combination. */
fun isCombo(checked: Set<PadButton>): Boolean = checked.size >= 2

/** The text on a combination button: its buttons in pad order, Start and Select shortened to fit the circle. */
fun comboLabel(buttons: Set<PadButton>): String =
    buttons.sorted().joinToString("+") {
        when (it) {
            PadButton.Start -> "ST"
            PadButton.Select -> "SE"
            else -> it.name
        }
    }

/** The short text or symbol on an action button. */
fun actionLabel(action: TouchAction): String =
    when (action) {
        TouchAction.QuickSave -> "QS"
        TouchAction.QuickLoad -> "QL"
        TouchAction.FastForward -> "▶▶"
        TouchAction.Rewind -> "◀◀"
        TouchAction.Menu -> "☰"
    }
