package dev.neolao.omniretro.settings

/** How far back a rewind can go. */
enum class RewindWindow(
    val id: String,
    val seconds: Int,
) {
    S5("5", 5),
    S10("10", 10),
    S20("20", 20),
}

/** The window stored as [id]; ten seconds for a missing or unknown one. */
fun rewindWindowOf(id: String?): RewindWindow = RewindWindow.entries.firstOrNull { it.id == id } ?: RewindWindow.S10

/** The gamepad button held to rewind, picked among the fast forward buttons; the left trigger for a missing or unknown one. */
fun rewindButtonOf(id: String?): FastForwardButton =
    FastForwardButton.entries.firstOrNull { it.id == id } ?: FastForwardButton.L2

/** The button that toggles fast forward: none when rewind is on and holds that same button, which it takes. */
fun fastForwardButtonFor(
    fastForward: FastForwardButton,
    rewindOn: Boolean,
    rewind: FastForwardButton,
): FastForwardButton {
    if (rewindOn && rewind != FastForwardButton.NONE && rewind == fastForward) {
        return FastForwardButton.NONE
    }
    return fastForward
}
