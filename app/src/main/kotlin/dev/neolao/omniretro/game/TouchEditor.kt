package dev.neolao.omniretro.game

import dev.neolao.omniretro.touch.CustomLayout
import dev.neolao.omniretro.touch.MAX_TOUCH_OPACITY
import dev.neolao.omniretro.touch.MIN_TOUCH_OPACITY
import dev.neolao.omniretro.touch.Rect
import dev.neolao.omniretro.touch.TouchControl
import dev.neolao.omniretro.touch.layoutToStore
import dev.neolao.omniretro.touch.moved
import dev.neolao.omniretro.touch.resized

/**
 * The touch controls being edited inside [area]: the working [layout] and [opacity] against the [entry] ones they
 * started from, and the [selected] control. [default] is what Reset goes back to.
 */
data class TouchEditor(
    val area: Rect,
    val default: CustomLayout,
    val entry: CustomLayout,
    val entryOpacity: Float,
    val layout: CustomLayout = entry,
    val opacity: Float = entryOpacity,
    val selected: TouchControl? = null,
) {
    /** Whether anything differs from what the editor was opened on. */
    val dirty: Boolean get() = layout != entry || opacity != entryOpacity

    /** What Done keeps of the layout: null when it is the default, which is then not stored. */
    val layoutToStore: CustomLayout? get() = layoutToStore(layout, default)

    fun select(control: TouchControl?): TouchEditor = copy(selected = control)

    /** Moves [control] by ([dx], [dy]) dp and selects it. */
    fun drag(
        control: TouchControl,
        dx: Float,
        dy: Float,
    ): TouchEditor = copy(layout = layout.moved(control, dx, dy, area), selected = control)

    /** Sizes the selected control to [factor] of its nominal size; nothing without a selection. */
    fun resize(factor: Float): TouchEditor {
        val control = selected ?: return this
        return copy(layout = layout.resized(control, factor, area))
    }

    /** Puts every control back to its default place and size; the opacity stays. */
    fun reset(): TouchEditor = copy(layout = default)

    fun withOpacity(value: Float): TouchEditor = copy(opacity = value.coerceIn(MIN_TOUCH_OPACITY, MAX_TOUCH_OPACITY))
}
