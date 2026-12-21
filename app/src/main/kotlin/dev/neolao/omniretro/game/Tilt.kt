package dev.neolao.omniretro.game

import dev.neolao.omniretro.options.TiltControl
import dev.neolao.omniretro.touch.TouchControl
import dev.neolao.omniretro.touch.padOf
import kotlin.math.abs
import kotlin.math.asin

private const val MATRIX_SIZE = 9
private const val UP_ROW_START = 6
private const val STICK_DEAD_ZONE = 1.5f

/**
 * The tilt of the phone from its neutral, in degrees, as the player sees the screen: [x] is positive when the right
 * edge of the screen goes down, [y] is positive when the bottom edge goes down (down is positive, like a gamepad's).
 */
data class Tilt(
    val x: Float,
    val y: Float,
)

/** What the player can tilt in a [system] game: the D-pad of any touch pad, the left stick when the pad has one. */
fun tiltControlsOf(system: String): List<TiltControl> {
    val pad = padOf(system)
    if (pad == null) {
        return listOf(TiltControl.OFF)
    }
    if (TouchControl.LeftStick in pad) {
        return listOf(TiltControl.OFF, TiltControl.DPAD, TiltControl.LEFT_STICK)
    }
    return listOf(TiltControl.OFF, TiltControl.DPAD)
}

/**
 * How the screen is turned from the phone's natural position, as `Display.getRotation` reports it: the phone axis
 * (0 = x, 1 = y) and the sign that point to the screen's right and to its bottom.
 */
enum class ScreenTurn(
    val rightAxis: Int,
    val rightSign: Int,
    val downAxis: Int,
    val downSign: Int,
) {
    R0(0, 1, 1, -1),
    R90(1, -1, 0, -1),
    R180(0, -1, 1, 1),
    R270(1, 1, 0, 1),
}

/** The turn for a display rotation (`Surface.ROTATION_0`, `_90`, `_180`, `_270` are 0 to 3); an unknown value is upright. */
fun screenTurnOf(rotation: Int): ScreenTurn =
    when (rotation) {
        1 -> ScreenTurn.R90
        2 -> ScreenTurn.R180
        3 -> ScreenTurn.R270
        else -> ScreenTurn.R0
    }

/**
 * The tilt of [current] relative to [neutral], both row-major 3x3 rotation matrices from the game rotation vector
 * (`SensorManager.getRotationMatrixFromVector`), for a screen turned by [turn].
 */
fun relativeTilt(
    neutral: FloatArray,
    current: FloatArray,
    turn: ScreenTurn,
): Tilt {
    require(neutral.size == MATRIX_SIZE && current.size == MATRIX_SIZE) { "A rotation matrix has 9 values" }
    return Tilt(
        edgeBelowHorizon(current, turn.rightAxis, turn.rightSign) -
            edgeBelowHorizon(neutral, turn.rightAxis, turn.rightSign),
        edgeBelowHorizon(current, turn.downAxis, turn.downSign) -
            edgeBelowHorizon(neutral, turn.downAxis, turn.downSign),
    )
}

/** Keeps the neutral of the tilt: the first reading, until [reset] or a different screen turn. */
class TiltReference {
    private var neutral: FloatArray? = null
    private var neutralTurn: ScreenTurn? = null

    fun tiltOf(
        current: FloatArray,
        turn: ScreenTurn,
    ): Tilt {
        var reference = neutral
        if (reference == null || turn != neutralTurn) {
            reference = current
            neutral = current
            neutralTurn = turn
        }
        return relativeTilt(reference, current, turn)
    }

    /** The next reading becomes the neutral. */
    fun reset() {
        neutral = null
    }
}

/**
 * The angle below the horizon of the screen edge that is the phone axis [axis] followed with [sign]; the third row of
 * the matrix is the world's up in phone axes, so the heading of the phone does not count.
 */
private fun edgeBelowHorizon(
    matrix: FloatArray,
    axis: Int,
    sign: Int,
): Float {
    val up = matrix[UP_ROW_START + axis]
    val sine = (-sign * up).coerceIn(-1f, 1f)
    return Math.toDegrees(asin(sine).toDouble()).toFloat()
}

/** -1, 0 or 1: the D-pad direction of a tilt of [angle] degrees, pressed beyond half of the [fullAngle]. */
fun dpadDirection(
    angle: Float,
    fullAngle: Int,
): Int {
    val threshold = fullAngle / 2f
    if (angle > threshold) {
        return 1
    }
    if (angle < -threshold) {
        return -1
    }
    return 0
}

/** The stick value, from -1 to 1, of a tilt of [angle] degrees: 1 at the [fullAngle], centred within the dead zone. */
fun stickValue(
    angle: Float,
    fullAngle: Int,
): Float {
    if (abs(angle) <= STICK_DEAD_ZONE) {
        return 0f
    }
    return (angle / fullAngle).coerceIn(-1f, 1f)
}

/** Whether the tilt drives [control] in this game: a control is chosen and the touch controls are in use (no gamepad). */
fun tiltDrives(
    gamepadPresent: Boolean,
    control: TiltControl,
): Boolean = !gamepadPresent && control != TiltControl.OFF

fun tiltActive(
    running: Boolean,
    onScreen: Boolean,
    gamepadPresent: Boolean,
    control: TiltControl,
): Boolean = running && onScreen && tiltDrives(gamepadPresent, control)

/** The touch control the tilt replaces, to hide while it is on; null when the tilt drives nothing. */
fun tiltedTouchControl(control: TiltControl): TouchControl.Default? =
    when (control) {
        TiltControl.OFF -> null
        TiltControl.DPAD -> TouchControl.Dpad
        TiltControl.LEFT_STICK -> TouchControl.LeftStick
    }

private data class TiltPush(
    val stick: Stick,
    val x: Float,
    val y: Float,
)

/** Sends the tilt through [send] as the D-pad hat or the left stick, only when the pushed value changes. */
class TiltOutput(
    private val send: (stick: Stick, x: Float, y: Float) -> Unit,
) {
    private var last: TiltPush? = null

    fun move(
        control: TiltControl,
        tilt: Tilt,
        fullAngle: Int,
    ) {
        val next = pushOf(control, tilt, fullAngle)
        if (next == null) {
            centre()
            return
        }
        val previous = last
        if (previous != null && previous.stick != next.stick) {
            centre()
        }
        // No push held means the stick rests at the centre.
        val held = last ?: TiltPush(next.stick, 0f, 0f)
        if (next == held) {
            return
        }
        send(next.stick, next.x, next.y)
        last = next
    }

    /** Lets go of what was pushed, once. */
    fun centre() {
        val previous = last
        if (previous == null) {
            return
        }
        send(previous.stick, 0f, 0f)
        last = null
    }

    private fun pushOf(
        control: TiltControl,
        tilt: Tilt,
        fullAngle: Int,
    ): TiltPush? =
        when (control) {
            TiltControl.OFF -> null
            TiltControl.DPAD ->
                TiltPush(
                    Stick.Dpad,
                    dpadDirection(tilt.x, fullAngle).toFloat(),
                    dpadDirection(tilt.y, fullAngle).toFloat(),
                )
            TiltControl.LEFT_STICK ->
                TiltPush(Stick.Left, stickValue(tilt.x, fullAngle), stickValue(tilt.y, fullAngle))
        }
}
