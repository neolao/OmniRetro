package dev.neolao.omniretro.game

import dev.neolao.omniretro.touch.CustomLayout
import dev.neolao.omniretro.touch.MAX_RELATIVE_SIZE
import dev.neolao.omniretro.touch.MAX_TOUCH_OPACITY
import dev.neolao.omniretro.touch.MIN_RELATIVE_SIZE
import dev.neolao.omniretro.touch.MIN_TOUCH_OPACITY
import dev.neolao.omniretro.touch.Rect
import dev.neolao.omniretro.touch.TouchControl
import dev.neolao.omniretro.touch.TouchPlacement
import dev.neolao.omniretro.touch.clearOf
import dev.neolao.omniretro.touch.customLayoutOf
import dev.neolao.omniretro.touch.layoutToStore
import dev.neolao.omniretro.touch.moved
import dev.neolao.omniretro.touch.resized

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
    ): TouchEditor = copy(layout = layout.moved(control, dx, dy, area).awayFromPanel(), selected = control)

    /** This editor with the toolbar at [rect], dp in the area's coordinates; controls under it move below it. */
    fun withPanel(rect: Rect): TouchEditor = copy(layout = layout.clearOf(rect, area), panel = rect)

    private fun CustomLayout.awayFromPanel(): CustomLayout {
        val forbidden = panel ?: return this
        return clearOf(forbidden, area)
    }

    /** Sizes the selected control to [factor] of its nominal size; nothing without a selection. */
    fun resize(factor: Float): TouchEditor {
        val control = selected ?: return this
        return copy(layout = layout.resized(control, factor, area).awayFromPanel())
    }

    /** The selected control's size as a share of today's default size, unclamped; 100% without a selection. */
    val selectedRelativeSize: Float
        get() {
            val control = selected ?: return 1f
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

    /** Puts every control back to its default place and size; the opacity stays. */
    fun reset(): TouchEditor = copy(layout = default)

    fun withOpacity(value: Float): TouchEditor = copy(opacity = value.coerceIn(MIN_TOUCH_OPACITY, MAX_TOUCH_OPACITY))
}
