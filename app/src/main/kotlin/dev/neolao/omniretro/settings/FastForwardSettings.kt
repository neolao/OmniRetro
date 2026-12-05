package dev.neolao.omniretro.settings

import android.view.KeyEvent
import android.view.MotionEvent

/** How many times faster the game runs while fast forward is on; [factor] is the frame speed handed to LibretroDroid. */
enum class FastForwardSpeed(
    val id: String,
    val factor: Int,
) {
    X2("2", 2),
    X3("3", 3),
    X4("4", 4),
}

/** The speed stored as [id]; times two for a missing or unknown one. */
fun fastForwardSpeedOf(id: String?): FastForwardSpeed =
    FastForwardSpeed.entries.firstOrNull { it.id == id } ?: FastForwardSpeed.X2

/** The gamepad button that toggles fast forward; [keyCode] is null when there is none, [axes] are its analog axes. */
enum class FastForwardButton(
    val id: String,
    val keyCode: Int?,
    val axes: List<Int>,
) {
    NONE("none", null, emptyList()),
    R2("r2", KeyEvent.KEYCODE_BUTTON_R2, listOf(MotionEvent.AXIS_RTRIGGER, MotionEvent.AXIS_GAS)),
    L2("l2", KeyEvent.KEYCODE_BUTTON_L2, listOf(MotionEvent.AXIS_LTRIGGER, MotionEvent.AXIS_BRAKE)),
    ;

    /** True when [code] is this button's key; the none button matches no key. */
    fun matches(code: Int): Boolean = keyCode == code
}

/** The button stored as [id]; the right trigger for a missing or unknown one. */
fun fastForwardButtonOf(id: String?): FastForwardButton =
    FastForwardButton.entries.firstOrNull { it.id == id } ?: FastForwardButton.R2
