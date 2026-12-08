package dev.neolao.omniretro.touch

/** The phase of a touch gesture sent to the game view. */
enum class StylusAction { DOWN, MOVE, UP }

/** One touch step: its [action] at ([x], [y]) pixels from the top left corner of the game view. */
data class MotionStep(
    val action: StylusAction,
    val x: Float,
    val y: Float,
)

/** Turns the stylus events into the touch gesture of the game view: one down, moves, one up. */
class StylusMotion {
    private var last: Point? = null

    /** The step of [event] with the picture at [picture] (dp) on a screen of [density]; null when nothing is down to lift. */
    fun map(
        event: StylusEvent,
        picture: Rect,
        density: Float,
    ): MotionStep? {
        val previous = last
        if (event is StylusEvent.Touch) {
            last = event.point
            var action = StylusAction.MOVE
            if (previous == null) {
                action = StylusAction.DOWN
            }
            return MotionStep(action, (event.point.x - picture.left) * density, (event.point.y - picture.top) * density)
        }
        if (previous == null) {
            return null
        }
        last = null
        return MotionStep(StylusAction.UP, (previous.x - picture.left) * density, (previous.y - picture.top) * density)
    }
}
