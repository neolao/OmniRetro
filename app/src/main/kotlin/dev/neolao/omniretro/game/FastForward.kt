package dev.neolao.omniretro.game

import dev.neolao.omniretro.settings.FastForwardSpeed

private const val NORMAL_FRAME_SPEED = 1

/** Whether the game runs fast, and at which [speed] when it does. */
data class FastForward(
    val speed: FastForwardSpeed,
    val on: Boolean = false,
) {
    /** The frame speed to give LibretroDroid: the chosen speed when on, normal when off. */
    val frameSpeed: Int
        get() {
            if (on) {
                return speed.factor
            }
            return NORMAL_FRAME_SPEED
        }

    fun toggled(): FastForward = copy(on = !on)

    fun withSpeed(value: FastForwardSpeed): FastForward = copy(speed = value)
}
