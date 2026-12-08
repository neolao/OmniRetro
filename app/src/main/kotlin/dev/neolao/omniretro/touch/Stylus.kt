package dev.neolao.omniretro.touch

import dev.neolao.omniretro.display.DsView
import dev.neolao.omniretro.display.touchArea

/** One finger as a touch event reports it, in dp; [onControl] is whether it went down on a control. */
data class Finger(
    val id: Long,
    val point: Point,
    val pressed: Boolean,
    val justPressed: Boolean,
    val onControl: Boolean,
)

/** What the stylus does: touch the lower screen at a point, or lift. */
sealed interface StylusEvent {
    data class Touch(
        val point: Point,
    ) : StylusEvent

    data object Release : StylusEvent
}

/** The lower, touch screen of the picture of [view] placed at [picture]; null when only the top screen is shown. */
fun lowerScreenRect(
    picture: Rect,
    view: DsView,
): Rect? {
    val area = touchArea(view)
    if (area == null) {
        return null
    }
    return Rect(
        picture.left + picture.width * area.left,
        picture.top + picture.height * area.top,
        picture.left + picture.width * area.right,
        picture.top + picture.height * area.bottom,
    )
}

/** Whether a finger put at [point] presses a control. */
fun isOnControl(
    placement: TouchPlacement,
    point: Point,
): Boolean =
    pressedButtons(placement, listOf(point)).isNotEmpty() || touchedActions(placement, listOf(point)).isNotEmpty()

/**
 * Follows the one finger that went down on the lower screen and no control: it is the stylus until it lifts, leaves
 * the screen or vanishes. Other fingers are left to the controls.
 */
class StylusTracker {
    /** The finger that is the stylus, null when none: it must not press controls. */
    var owner: Long? = null
        private set

    private val leftScreen = mutableSetOf<Long>()

    /** The fingers that press no control: the stylus and every finger that began as the stylus and left the screen, until it lifts. */
    val excluded: Set<Long>
        get() = leftScreen + listOfNotNull(owner)

    /** What the stylus does given every [fingers] of the event and the lower screen [area]; null when it is idle, else a touch or a release for every event while it is held. */
    fun update(
        fingers: List<Finger>,
        area: Rect?,
    ): StylusEvent? {
        leftScreen.retainAll(fingers.filter { it.pressed }.map { it.id }.toSet())
        val held = owner
        if (held == null) {
            return claim(fingers, area)
        }
        val finger = fingers.firstOrNull { it.id == held }
        if (finger == null || !finger.pressed || area == null || !area.contains(finger.point)) {
            if (finger != null && finger.pressed) {
                leftScreen.add(held)
            }
            owner = null
            return StylusEvent.Release
        }
        return StylusEvent.Touch(finger.point)
    }

    private fun claim(
        fingers: List<Finger>,
        area: Rect?,
    ): StylusEvent? {
        if (area == null) {
            return null
        }
        val finger = fingers.firstOrNull { it.justPressed && !it.onControl && area.contains(it.point) }
        if (finger == null) {
            return null
        }
        owner = finger.id
        return StylusEvent.Touch(finger.point)
    }

    /** The gesture ended without a lift: releases a stylus still held. */
    fun cancel(): StylusEvent? {
        leftScreen.clear()
        if (owner == null) {
            return null
        }
        owner = null
        return StylusEvent.Release
    }
}
