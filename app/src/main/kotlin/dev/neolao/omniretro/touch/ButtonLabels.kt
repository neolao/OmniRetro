package dev.neolao.omniretro.touch

private val MEGA_DRIVE_LABELS = mapOf(PadButton.Y to "A", PadButton.B to "B", PadButton.A to "C")
private val MASTER_SYSTEM_LABELS = mapOf(PadButton.B to "1", PadButton.A to "2")
private val ATARI_2600_LABELS =
    mapOf(PadButton.B to "Fire", PadButton.Start to "Reset", PadButton.L to "Diff A", PadButton.L2 to "Diff B")
private val ATARI_7800_LABELS = mapOf(PadButton.B to "1", PadButton.A to "2", PadButton.Start to "Pause")
private val LYNX_LABELS = mapOf(PadButton.L to "Option 1", PadButton.R to "Option 2", PadButton.Start to "Pause")

/** The labels of the buttons whose text is not their RetroPad name, per system (id as the game library names it). */
internal val BUTTON_LABELS_BY_SYSTEM: Map<String, Map<PadButton, String>> =
    mapOf(
        "md" to MEGA_DRIVE_LABELS,
        "sms" to MASTER_SYSTEM_LABELS,
        "gg" to MASTER_SYSTEM_LABELS,
        "atari2600" to ATARI_2600_LABELS,
        "atari7800" to ATARI_7800_LABELS,
        "lynx" to LYNX_LABELS,
    )

/** The text [button] shows to the player on [system]: its own label there, else its RetroPad name. */
fun buttonLabel(
    system: String,
    button: PadButton,
): String = ownLabel(system, button) ?: button.name

/** The label [button] has of its own on [system], or null when it shows the generic text. */
fun ownLabel(
    system: String,
    button: PadButton,
): String? = BUTTON_LABELS_BY_SYSTEM[system]?.get(button)

/** The label a [control] has of its own on [system]: that of its single button; null for a combination, an action or the D-pad. */
fun ownLabelOf(
    control: TouchControl,
    system: String,
): String? {
    val button = control.buttons.singleOrNull()
    if (button == null) {
        return null
    }
    return ownLabel(system, button)
}
