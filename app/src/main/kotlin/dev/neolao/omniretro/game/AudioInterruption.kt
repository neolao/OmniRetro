package dev.neolao.omniretro.game

// The AudioManager.AUDIOFOCUS_LOSS* codes, kept as plain Ints so the decision runs on the JVM.
private const val FOCUS_LOSS = -1
private const val FOCUS_LOSS_TRANSIENT = -2

/**
 * Another app took the sound for a while (a call, music): the game pauses. A short sound that only asks to lower the
 * volume (LOSS_TRANSIENT_CAN_DUCK) leaves the game running: the system ducks it by itself on Android 8+, below the
 * game keeps its volume.
 */
internal fun pausesOnFocusChange(
    change: Int,
    state: GameState,
): Boolean = state == GameState.Running && (change == FOCUS_LOSS || change == FOCUS_LOSS_TRANSIENT)

/** The headset or the Bluetooth speaker went away: the sound would jump to the phone speaker, so the game pauses. */
internal fun pausesOnNoisy(state: GameState): Boolean = state == GameState.Running

/** Android refused the sound (a call is going on): the game goes back to the pause menu, the player can try again. */
internal fun pausesOnFocusRequest(
    granted: Boolean,
    state: GameState,
): Boolean = !granted && state == GameState.Running
