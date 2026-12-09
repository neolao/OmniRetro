package dev.neolao.omniretro.touch

private val GBA_PAD =
    listOf(
        TouchControl.Dpad,
        TouchControl.A,
        TouchControl.B,
        TouchControl.L,
        TouchControl.R,
        TouchControl.Start,
        TouchControl.Select,
    )

private val TWO_BUTTON_PAD =
    listOf(TouchControl.Dpad, TouchControl.A, TouchControl.B, TouchControl.Start, TouchControl.Select)

/** Y, B and A are the RetroPad buttons Genesis Plus GX reads as the A, B and C buttons, drawn in that order. */
private val MEGA_DRIVE_PAD =
    listOf(TouchControl.Dpad, TouchControl.Y, TouchControl.B, TouchControl.A, TouchControl.Start)

private val MASTER_SYSTEM_PAD = listOf(TouchControl.Dpad, TouchControl.B, TouchControl.A, TouchControl.Start)

/** Stella reads the RetroPad B as the fire button, Start as Reset, Select as Select, and L and L2 as the left difficulty A and B. */
private val ATARI_2600_PAD =
    listOf(
        TouchControl.Dpad,
        TouchControl.B,
        TouchControl.L,
        TouchControl.L2,
        TouchControl.Start,
        TouchControl.Select,
    )

/** ProSystem reads the RetroPad B and A as buttons 1 and 2 and Start as Pause. */
private val ATARI_7800_PAD =
    listOf(TouchControl.Dpad, TouchControl.B, TouchControl.A, TouchControl.Start, TouchControl.Select)

/** Handy reads L and R as Option 1 and Option 2 and Start as Pause. */
private val LYNX_PAD =
    listOf(
        TouchControl.Dpad,
        TouchControl.A,
        TouchControl.B,
        TouchControl.L,
        TouchControl.R,
        TouchControl.Start,
    )

private val SNES_PAD =
    listOf(
        TouchControl.Dpad,
        TouchControl.A,
        TouchControl.B,
        TouchControl.X,
        TouchControl.Y,
        TouchControl.L,
        TouchControl.R,
        TouchControl.Start,
        TouchControl.Select,
    )

/**
 * The default controls of the gamepad of [system] (its id, as the game library names it), in drawing order: exactly
 * its buttons. Null for a system with no known pad: it has no touch controls.
 */
fun padOf(system: String): List<TouchControl.Default>? =
    when (system) {
        "gba" -> GBA_PAD
        "nes", "gb", "gbc" -> TWO_BUTTON_PAD
        "md" -> MEGA_DRIVE_PAD
        "sms", "gg" -> MASTER_SYSTEM_PAD
        "snes", "nds" -> SNES_PAD
        "atari2600" -> ATARI_2600_PAD
        "atari7800" -> ATARI_7800_PAD
        "lynx" -> LYNX_PAD
        else -> null
    }

/** The buttons a combination can press on [pad]: the pad's own buttons that are not the D-pad, in button order. */
fun comboButtonsOf(pad: List<TouchControl.Default>): List<PadButton> =
    pad.flatMap { it.buttons }.filter { it in COMBO_BUTTONS }.sorted()
