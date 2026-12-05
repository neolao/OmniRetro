package dev.neolao.omniretro.game

import dev.neolao.omniretro.touch.CustomLayout
import dev.neolao.omniretro.touch.MAX_ADDED_BUTTONS
import dev.neolao.omniretro.touch.MAX_RELATIVE_SIZE
import dev.neolao.omniretro.touch.MAX_TOUCH_OPACITY
import dev.neolao.omniretro.touch.MIN_RELATIVE_SIZE
import dev.neolao.omniretro.touch.MIN_TOUCH_OPACITY
import dev.neolao.omniretro.touch.PadButton
import dev.neolao.omniretro.touch.Rect
import dev.neolao.omniretro.touch.TouchAction
import dev.neolao.omniretro.touch.TouchControl
import dev.neolao.omniretro.touch.TouchPlacement
import dev.neolao.omniretro.touch.adding
import dev.neolao.omniretro.touch.clearOf
import dev.neolao.omniretro.touch.customLayoutOf
import dev.neolao.omniretro.touch.hiding
import dev.neolao.omniretro.touch.moved
import dev.neolao.omniretro.touch.nextId
import dev.neolao.omniretro.touch.removing
import dev.neolao.omniretro.touch.resized
import dev.neolao.omniretro.touch.showing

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
 * the toolbar [panel] is forbidden to controls: they are kept just below it.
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
) {
    val default: CustomLayout = customLayoutOf(defaultPlacement, area)

    val landscape: Boolean get() = defaultPlacement.landscape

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

    /** Moves [control] by ([dx], [dy]) dp and selects it. */
    fun drag(
        control: TouchControl,
        dx: Float,
        dy: Float,
    ): TouchEditor = copy(layout = layout.moved(control, dx, dy, area).awayFromPanel(), selected = control)

    /** This editor with the toolbar at [rect], dp in the area's coordinates; controls under it move below it. */
    fun withPanel(rect: Rect): TouchEditor = copy(layout = layout.clearOf(rect, area), panel = rect)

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
            return layout.spots.getValue(control).size / defaultPlacement.scale
        }

    /** The slider range: half to double of the default size, widened to hold the selected control's current size. */
    val sliderRange: ClosedFloatingPointRange<Float>
        get() {
            val shown = selectedRelativeSize
            return minOf(MIN_RELATIVE_SIZE, shown)..maxOf(MAX_RELATIVE_SIZE, shown)
        }

    /** Sizes the selected control to [relative] of today's default size. */
    fun resizeRelative(relative: Float): TouchEditor = resize(relative * defaultPlacement.scale)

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
