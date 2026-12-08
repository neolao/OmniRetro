package dev.neolao.omniretro.touch

private val MEGA_DRIVE_LABELS = mapOf(PadButton.Y to "A", PadButton.B to "B", PadButton.A to "C")
private val MASTER_SYSTEM_LABELS = mapOf(PadButton.B to "1", PadButton.A to "2")

/** The labels of the buttons whose text is not their RetroPad name, per system (id as the game library names it). */
internal val BUTTON_LABELS_BY_SYSTEM: Map<String, Map<PadButton, String>> =
    mapOf("md" to MEGA_DRIVE_LABELS, "sms" to MASTER_SYSTEM_LABELS, "gg" to MASTER_SYSTEM_LABELS)

/** The text [button] shows to the player on [system]: its own label there, else its RetroPad name. */
fun buttonLabel(
    system: String,
    button: PadButton,
): String {
    val label = BUTTON_LABELS_BY_SYSTEM[system]?.get(button)
    if (label == null) {
        return button.name
    }
    return label
}
