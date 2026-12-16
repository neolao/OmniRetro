package dev.neolao.omniretro.touch

/** A button of the on-screen gamepad, named by what it is, not by how a backend receives it. */
enum class PadButton {
    Up,
    Down,
    Left,
    Right,
    A,
    B,
    X,
    Y,
    L,
    R,
    L2,
    R2,
    Start,
    Select,

    /** The right stick pushed to full deflection: the C buttons of the Nintendo 64. */
    RightStickUp,
    RightStickDown,
    RightStickLeft,
    RightStickRight,
}
