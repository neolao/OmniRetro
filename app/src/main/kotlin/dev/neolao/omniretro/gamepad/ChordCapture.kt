package dev.neolao.omniretro.gamepad

import android.view.KeyEvent

/** Why a try at the pause combination is turned down. */
sealed interface ChordRejection {
    /** One button was pressed and released alone. */
    data object SingleButton : ChordRejection

    /** The same button came down twice. */
    data object SameButton : ChordRejection

    /** The button already serves the shortcut [role], Pause excepted. */
    data class Used(
        val role: Role,
    ) : ChordRejection
}

sealed interface ChordCaptureResult {
    data class Accepted(
        val chord: Pair<Int, Int>,
    ) : ChordCaptureResult

    data class Rejected(
        val reason: ChordRejection,
    ) : ChordCaptureResult
}

private val DPAD_KEYS =
    setOf(
        KeyEvent.KEYCODE_DPAD_UP,
        KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_DPAD_LEFT,
        KeyEvent.KEYCODE_DPAD_RIGHT,
    )

/**
 * Waiting for two buttons of the pad [pad] held together. Until a combination is accepted it takes every key of that
 * pad, so none navigates; then it lets them through so the dialog's buttons can be reached. A game button may be part of
 * the combination; a button of a shortcut of [mapping] may not, Pause excepted. Keys held when the dialog opened ([heldAtOpen]), repeats and
 * directions are ignored.
 */
class ChordCapture(
    private val pad: String,
    heldAtOpen: Set<Int>,
    private val mapping: PadMapping,
) {
    private val ignored = heldAtOpen.toMutableSet()
    private val pressed = linkedSetOf<Int>()

    /** The buttons held now, in the order they went down. */
    val held: List<Int> get() = pressed.toList()

    var result: ChordCaptureResult? = null
        private set

    /** True when the event is the capture's: it must not reach the rest of the screen. */
    fun handle(key: CaptureKey): Boolean {
        if (!key.gamepad || padNameOf(key.padName) != pad || result is ChordCaptureResult.Accepted) {
            return false
        }
        if (key.down) {
            down(key)
        } else {
            up(key.keyCode)
        }
        return true
    }

    private fun down(key: CaptureKey) {
        val keyCode = key.keyCode
        if (key.repeat || keyCode in ignored || keyCode in DPAD_KEYS) {
            return
        }
        result = null
        val role = mapping.shortcutHolding(keyCode)
        if (role != null) {
            result = ChordCaptureResult.Rejected(ChordRejection.Used(role))
            return
        }
        if (!pressed.add(keyCode)) {
            result = ChordCaptureResult.Rejected(ChordRejection.SameButton)
            return
        }
        if (pressed.size == 2) {
            result = ChordCaptureResult.Accepted(chordOf(pressed.first(), pressed.last()))
        }
    }

    private fun up(keyCode: Int) {
        ignored.remove(keyCode)
        if (result == null && pressed.size == 1 && keyCode in pressed) {
            result = ChordCaptureResult.Rejected(ChordRejection.SingleButton)
        }
        pressed.remove(keyCode)
    }
}
