package dev.neolao.omniretro.touch

/**
 * A touch control with its nominal size in dp (scale 1): [width] by [height], or a diameter for a round control.
 * [button] is the pad button it presses, null for the D-pad which presses directions.
 */
enum class TouchControl(
    val button: PadButton?,
    val round: Boolean,
    val width: Float,
    val height: Float,
) {
    Dpad(null, true, DPAD_SIZE, DPAD_SIZE),
    A(PadButton.A, true, AB_DIAMETER, AB_DIAMETER),
    B(PadButton.B, true, AB_DIAMETER, AB_DIAMETER),
    L(PadButton.L, false, SHOULDER_WIDTH, SHOULDER_HEIGHT),
    R(PadButton.R, false, SHOULDER_WIDTH, SHOULDER_HEIGHT),
    Start(PadButton.Start, false, PILL_WIDTH, PILL_HEIGHT),
    Select(PadButton.Select, false, PILL_WIDTH, PILL_HEIGHT),
}
