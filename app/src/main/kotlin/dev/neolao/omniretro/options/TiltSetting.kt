package dev.neolao.omniretro.options

import kotlin.math.abs

/** What the phone's tilt drives; [id] is what is stored, so it must never change. */
enum class TiltControl(
    val id: String,
) {
    OFF("off"),
    DPAD("dpad"),
    LEFT_STICK("leftStick"),
    ;

    companion object {
        /** The control stored as [id]; off for a missing or unknown id. */
        fun fromId(id: String?): TiltControl = entries.firstOrNull { it.id == id } ?: OFF
    }
}

/** The tilt angles a player can choose for a full press, in degrees. */
val TILT_ANGLES: List<Int> = (5..45 step 5).toList()

/** The tilt of one game: what it drives and the [angle] of a full press, in degrees. */
data class TiltSetting(
    val control: TiltControl,
    val angle: Int,
) {
    companion object {
        const val DEFAULT_ANGLE = 20

        val OFF = TiltSetting(TiltControl.OFF, DEFAULT_ANGLE)

        fun snapAngle(angle: Int): Int = TILT_ANGLES.minBy { abs(it - angle) }

        /** The angle stored as [text]; the default for an unreadable one. */
        fun angleFromText(text: String): Int {
            val angle = text.toIntOrNull()
            if (angle == null) {
                return DEFAULT_ANGLE
            }
            return snapAngle(angle)
        }
    }
}
