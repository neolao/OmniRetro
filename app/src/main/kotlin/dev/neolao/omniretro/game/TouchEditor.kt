package dev.neolao.omniretro.game

import dev.neolao.omniretro.touch.CustomLayout
import dev.neolao.omniretro.touch.Guides
import dev.neolao.omniretro.touch.MAX_ADDED_BUTTONS
import dev.neolao.omniretro.touch.MAX_RELATIVE_SIZE
import dev.neolao.omniretro.touch.MAX_TOUCH_OPACITY
import dev.neolao.omniretro.touch.MIN_RELATIVE_SIZE
import dev.neolao.omniretro.touch.MIN_TOUCH_OPACITY
import dev.neolao.omniretro.touch.PadButton
import dev.neolao.omniretro.touch.Point
import dev.neolao.omniretro.touch.Rect
import dev.neolao.omniretro.touch.TouchAction
import dev.neolao.omniretro.touch.TouchControl
import dev.neolao.omniretro.touch.TouchPlacement
import dev.neolao.omniretro.touch.adding
import dev.neolao.omniretro.touch.applyTo
import dev.neolao.omniretro.touch.clearOf
import dev.neolao.omniretro.touch.customLayoutOf
import dev.neolao.omniretro.touch.heldGuides
import dev.neolao.omniretro.touch.hiding
import dev.neolao.omniretro.touch.movedTo
import dev.neolao.omniretro.touch.nextId
import dev.neolao.omniretro.touch.removing
import dev.neolao.omniretro.touch.resized
import dev.neolao.omniretro.touch.shapeAround
import dev.neolao.omniretro.touch.showing
import dev.neolao.omniretro.touch.snapCentre
import dev.neolao.omniretro.touch.snapSize

/** One nudge: an arrow press or a TalkBack action. */
const val NUDGE_DP = 8f

/** What Done does to the stored layout of the edited system and orientation. */
sealed interface LayoutChange {
    /** The player changed no control: what is stored stays as it is. */
    data object Keep : LayoutChange

    /** The layout is the default one: the stored layout is removed. */
    data object Clear : LayoutChange

    /** The stored layout becomes [layout]. */
    data class Store(
        val layout: CustomLayout,
    ) : LayoutChange
}

/**
 * The touch controls being edited inside [area]: the working [layout] and [opacity] against the [entry] ones they
 * started from, and the [selected] control. The session is frozen on the [defaultPlacement] it was opened with:
 * [default], what Reset goes back to, and [landscape], the orientation Done saves into, come from it. Once known,
 * the toolbar [panel] is forbidden to controls: they are kept just below it. With the [magnet] on, a drag snaps
 * onto other controls and the touch area and the lines it holds are the [guides]; [snapEngaged] tells that the last
 * drag step newly held one.
 */
data class TouchEditor(
    val defaultPlacement: TouchPlacement,
    val area: Rect,
    val entry: CustomLayout,
    val entryOpacity: Float,
    val layout: CustomLayout = entry,
    val opacity: Float = entryOpacity,
    val selected: TouchControl? = null,
    val panel: Rect? = null,
    val magnet: Boolean = true,
    val guides: Guides = Guides(),
    val snapEngaged: Boolean = false,
) {
    val default: CustomLayout = customLayoutOf(defaultPlacement, area)

    val landscape: Boolean get() = defaultPlacement.landscape

    /** The default controls of the edited console's pad, in drawing order. */
    val pad: List<TouchControl.Default> get() = defaultPlacement.controls.keys.filterIsInstance<TouchControl.Default>()

    /** The entry layout as shown: pushed out of the panel, which is not a player change. */
    private val shownEntry: CustomLayout get() = entry.awayFromPanel()

    /** The default layout as shown: pushed out of the panel. */
    private val shownDefault: CustomLayout get() = default.awayFromPanel()

    /** Whether anything differs from what the editor was opened on. */
    val dirty: Boolean get() = layout != shownEntry || opacity != entryOpacity

    /** What Done does to the stored layout: nothing when the player left the controls alone. */
    val layoutChange: LayoutChange
        get() {
            if (layout == shownEntry) {
                return LayoutChange.Keep
            }
            if (layout == shownDefault) {
                return LayoutChange.Clear
            }
            return LayoutChange.Store(layout)
        }

    fun select(control: TouchControl?): TouchEditor = copy(selected = control)

    /** Puts the centre of [control] where the finger holds it, [raw] in dp, snapped when the magnet is on; selects it. */
    fun dragTo(
        control: TouchControl,
        raw: Point,
    ): TouchEditor {
        val candidates = snapCandidates(control)
        var centre = raw
        if (magnet) {
            val size = layout.spots.getValue(control).size
            centre = snapCentre(control.shapeAround(raw, size).bounds, candidates)
        }
        val moved = layout.movedTo(control, centre, area).awayFromPanel()
        var held = Guides()
        if (magnet) {
            held = heldGuides(moved.boundsOf(control), candidates)
        }
        return copy(layout = moved, selected = control, guides = held, snapEngaged = held.isNewSince(guides))
    }

    /** Selects the shown control [step] (1 or -1) places after the selected one in drawing order, wrapping round. */
    fun selectBy(step: Int): TouchEditor {
        val shown =
            layout
                .applyTo(defaultPlacement, area)
                .controls.keys
                .toList()
        if (shown.isEmpty()) {
            return this
        }
        val at = shown.indexOf(selected)
        if (at < 0 && step < 0) {
            return copy(selected = shown.last())
        }
        return copy(selected = shown[(at + step).mod(shown.size)])
    }

    /** Moves the selected control by ([dx], [dy]) dp, without snapping; nothing without a selection. */
    fun nudge(
        dx: Float,
        dy: Float,
    ): TouchEditor {
        val control = selected
        if (control == null) {
            return this
        }
        val centre =
            layout
                .applyTo(defaultPlacement, area)
                .controls
                .getValue(control)
                .center
        val moved = layout.movedTo(control, Point(centre.x + dx, centre.y + dy), area).awayFromPanel()
        return copy(layout = moved, guides = Guides(), snapEngaged = false)
    }

    /** The finger left the control: no guide stays. */
    fun endDrag(): TouchEditor = copy(guides = Guides(), snapEngaged = false)

    fun toggleMagnet(): TouchEditor = copy(magnet = !magnet, guides = Guides(), snapEngaged = false)

    /** What a dragged [control] snaps onto: the other shown controls, then the touch area. */
    private fun snapCandidates(control: TouchControl): List<Rect> {
        val others = layout.applyTo(defaultPlacement, area).controls - control
        return others.values.map { it.bounds } + area
    }

    private fun CustomLayout.boundsOf(control: TouchControl): Rect =
        applyTo(defaultPlacement, area).controls.getValue(control).bounds

    /**
     * This editor with the toolbar at [rect], dp in the area's coordinates; controls under it move below it. A control
     * the player left alone is placed again from its entry spot, so a toolbar that was taller leaves no trace.
     */
    fun withPanel(rect: Rect): TouchEditor {
        val shown = shownEntry.spots
        val untouched = entry.spots.filterKeys { it in layout.spots && layout.spots[it] == shown[it] }
        return copy(layout = layout.copy(spots = layout.spots + untouched).clearOf(rect, area), panel = rect)
    }

    private fun CustomLayout.awayFromPanel(): CustomLayout {
        val forbidden = panel
        if (forbidden == null) {
            return this
        }
        return clearOf(forbidden, area)
    }

    /** Whether another button can still be added. */
    val canAdd: Boolean get() = layout.added.size < MAX_ADDED_BUTTONS

    /** Hides the selected default control and unselects it; nothing for an added button or without a selection. */
    fun hide(): TouchEditor {
        val control = selected
        if (control !is TouchControl.Default) {
            return this
        }
        return copy(layout = layout.hiding(control), selected = null)
    }

    /** Shows the hidden default [control] again at its default place and selects it. */
    fun show(control: TouchControl.Default): TouchEditor {
        val spot = default.spots.getValue(control)
        return copy(layout = layout.showing(control, spot).awayFromPanel(), selected = control)
    }

    /** Adds a button pressing all of [buttons] at once and selects it; nothing once the limit is reached. */
    fun addCombo(buttons: Set<PadButton>): TouchEditor = add(TouchControl.Combo(layout.nextId(), buttons))

    /** Adds a button triggering [action] and selects it; nothing once the limit is reached. */
    fun addAction(action: TouchAction): TouchEditor = add(TouchControl.Action(layout.nextId(), action))

    private fun add(control: TouchControl): TouchEditor {
        if (!canAdd) {
            return this
        }
        return copy(layout = layout.adding(control, area, defaultPlacement.scale).awayFromPanel(), selected = control)
    }

    /** Removes the selected added button and unselects it; nothing for a default control or without a selection. */
    fun remove(): TouchEditor {
        val control = selected
        if (control == null || control is TouchControl.Default) {
            return this
        }
        return copy(layout = layout.removing(control), selected = null)
    }

    /** Sizes the selected control to [factor] of its nominal size; nothing without a selection. */
    fun resize(factor: Float): TouchEditor {
        val control = selected
        if (control == null) {
            return this
        }
        return copy(layout = layout.resized(control, factor, area).awayFromPanel())
    }

    /** The selected control's size as a share of today's default size, unclamped; 100% without a selection. */
    val selectedRelativeSize: Float
        get() {
            val control = selected
            if (control == null) {
                return 1f
            }
            return layout.spots.getValue(control).size / defaultSizeOf(control)
        }

    /** The slider range: half to double of the default size, widened to hold the selected control's current size. */
    val sliderRange: ClosedFloatingPointRange<Float>
        get() {
            val shown = selectedRelativeSize
            return minOf(MIN_RELATIVE_SIZE, shown)..maxOf(MAX_RELATIVE_SIZE, shown)
        }

    /** Sizes the selected control to [relative] of today's default size, snapped when [snap] is asked and the magnet is on. */
    fun resizeRelative(
        relative: Float,
        snap: Boolean,
    ): TouchEditor {
        val control = selected
        var snapped = relative
        if (snap && magnet && control != null) {
            snapped = snapSize(relative, sizeCandidates(control))
        }
        if (control == null) {
            return this
        }
        return resize(snapped * defaultSizeOf(control))
    }

    /** 100% and the sizes, as shares of the default size, of the other shown controls of the same nominal shape. */
    private fun sizeCandidates(control: TouchControl): List<Float> {
        val sameShape = layout.spots.filterKeys { it != control && it.sameShapeAs(control) }
        return listOf(1f) + sameShape.map { (other, spot) -> spot.size / defaultSizeOf(other) }
    }

    /** The size [control] has in the default layout; an added button, absent from it, has the placement scale. */
    private fun defaultSizeOf(control: TouchControl): Float = default.spots[control]?.size ?: defaultPlacement.scale

    private fun TouchControl.sameShapeAs(other: TouchControl): Boolean =
        round == other.round && width == other.width && height == other.height

    /** Puts every control back to its default place and size, out of the panel; the opacity stays. */
    fun reset(): TouchEditor {
        val control = selected
        val kept = control != null && control in shownDefault.spots
        if (kept) {
            return copy(layout = shownDefault)
        }
        return copy(layout = shownDefault, selected = null)
    }

    fun withOpacity(value: Float): TouchEditor = copy(opacity = value.coerceIn(MIN_TOUCH_OPACITY, MAX_TOUCH_OPACITY))
}
