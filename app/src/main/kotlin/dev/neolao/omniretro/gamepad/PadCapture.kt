package dev.neolao.omniretro.gamepad

import android.view.KeyEvent

/** A key event, or an analog trigger turned into its key, as the capture dialog sees it. */
data class CaptureKey(
    val gamepad: Boolean,
    val padName: String?,
    val keyCode: Int,
    val down: Boolean,
    val repeat: Boolean,
)

/** [consumed] keeps the event from the rest of the screen; [input] is the key to assign, if the event gives one. */
data class CaptureOutcome(
    val consumed: Boolean,
    val input: Int?,
)

private val DPAD_KEYS =
    setOf(KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT)

/**
 * Waiting for a button of the pad [pad]. It takes every key of that pad, so none of them navigates or goes back, and
 * assigns a fresh press: not a repeat, not a key still held from before the dialog opened ([held]), not a direction.
 */
class PadCapture(
    private val pad: String,
    held: Set<Int>,
) {
    private val ignored = held.toMutableSet()

    fun handle(key: CaptureKey): CaptureOutcome {
        if (!key.gamepad || padNameOf(key.padName) != pad) {
            return CaptureOutcome(consumed = false, input = null)
        }
        if (!key.down) {
            ignored.remove(key.keyCode)
            return CaptureOutcome(consumed = true, input = null)
        }
        if (key.repeat || key.keyCode in ignored || key.keyCode in DPAD_KEYS) {
            return CaptureOutcome(consumed = true, input = null)
        }
        return CaptureOutcome(consumed = true, input = key.keyCode)
    }
}
