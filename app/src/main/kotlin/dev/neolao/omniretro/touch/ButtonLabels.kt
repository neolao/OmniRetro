package dev.neolao.omniretro.touch

private val MEGA_DRIVE_LABELS = mapOf(PadButton.Y to "A", PadButton.B to "B", PadButton.A to "C")
private val PLAYSTATION_LABELS =
    mapOf(
        PadButton.B to "\u2715",
        PadButton.A to "\u25CB",
        PadButton.Y to "\u25A1",
        PadButton.X to "\u25B3",
        PadButton.L to "L1",
        PadButton.R to "R1",
    )
private val PSP_LABELS = PLAYSTATION_LABELS + mapOf(PadButton.L to "L", PadButton.R to "R")
private val NINTENDO_64_LABELS =
    mapOf(
        PadButton.B to "A",
        PadButton.Y to "B",
        PadButton.L2 to "Z",
        PadButton.RightStickUp to "C",
        PadButton.RightStickDown to "C",
        PadButton.RightStickLeft to "C",
        PadButton.RightStickRight to "C",
    )
private val MASTER_SYSTEM_LABELS = mapOf(PadButton.B to "1", PadButton.A to "2")
private val ATARI_2600_LABELS =
    mapOf(PadButton.B to "Fire", PadButton.Start to "Reset", PadButton.L to "Diff A", PadButton.L2 to "Diff B")
private val ATARI_7800_LABELS = mapOf(PadButton.B to "1", PadButton.A to "2", PadButton.Start to "Pause")
private val PC_ENGINE_LABELS = mapOf(PadButton.A to "I", PadButton.B to "II", PadButton.Start to "Run")
private val NEO_GEO_POCKET_LABELS = mapOf(PadButton.B to "A", PadButton.A to "B", PadButton.Start to "Option")
private val WONDERSWAN_LABELS =
    mapOf(PadButton.R2 to "Y1", PadButton.R to "Y2", PadButton.L2 to "Y3", PadButton.L to "Y4")
private val WONDERSWAN_VERTICAL_LABELS =
    mapOf(
        PadButton.Y to "X1",
        PadButton.X to "X2",
        PadButton.A to "X3",
        PadButton.B to "X4",
        PadButton.L to "A",
        PadButton.R to "B",
    )
private val ARCADE_LABELS =
    mapOf(
        PadButton.B to "1",
        PadButton.A to "2",
        PadButton.Y to "3",
        PadButton.X to "4",
        PadButton.L to "5",
        PadButton.R to "6",
        PadButton.Select to "Coin",
    )
private val LYNX_LABELS = mapOf(PadButton.L to "Option 1", PadButton.R to "Option 2", PadButton.Start to "Pause")

/** The labels of the buttons whose text is not their RetroPad name, per pad id (see [padOf]). */
internal val BUTTON_LABELS_BY_SYSTEM: Map<String, Map<PadButton, String>> =
    mapOf(
        "md" to MEGA_DRIVE_LABELS,
        "segacd" to MEGA_DRIVE_LABELS,
        "psx" to PLAYSTATION_LABELS,
        "psp" to PSP_LABELS,
        "n64" to NINTENDO_64_LABELS,
        "sms" to MASTER_SYSTEM_LABELS,
        "gg" to MASTER_SYSTEM_LABELS,
        "atari2600" to ATARI_2600_LABELS,
        "atari7800" to ATARI_7800_LABELS,
        "lynx" to LYNX_LABELS,
        "pce" to PC_ENGINE_LABELS,
        "pcecd" to PC_ENGINE_LABELS,
        "ngp" to NEO_GEO_POCKET_LABELS,
        "ngc" to NEO_GEO_POCKET_LABELS,
        "ws" to WONDERSWAN_LABELS,
        "wsc" to WONDERSWAN_LABELS,
        "ws_vertical" to WONDERSWAN_VERTICAL_LABELS,
        "wsc_vertical" to WONDERSWAN_VERTICAL_LABELS,
        "arcade" to ARCADE_LABELS,
        "arcade_vertical" to ARCADE_LABELS,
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

/**
 * The names the gamepad screen shows for [button] of [system]: its name on each pad of the system that uses it, the
 * horizontal one first, without repeating a name. A console with one pad gives one name.
 */
fun buttonNames(
    system: String,
    button: PadButton,
): List<String> {
    val used = padIdsOf(system).filter { padId -> padOf(padId).orEmpty().any { button in it.buttons } }
    if (used.isEmpty()) {
        return listOf(buttonLabel(system, button))
    }
    return used.map { buttonLabel(it, button) }.distinct()
}
