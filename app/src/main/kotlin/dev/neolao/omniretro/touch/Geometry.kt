package dev.neolao.omniretro.touch

import kotlin.math.hypot

/** A position in dp, x to the right and y downwards. */
data class Point(val x: Float, val y: Float)

/** A rectangle in dp. */
data class Rect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val center: Point get() = Point((left + right) / 2, (top + bottom) / 2)

    fun contains(point: Point): Boolean = point.x in left..right && point.y in top..bottom

    /** This rectangle grown around its centre to be at least [minimum] wide and tall. */
    fun atLeast(minimum: Float): Rect {
        val growX = maxOf(0f, minimum - width) / 2
        val growY = maxOf(0f, minimum - height) / 2
        return Rect(left - growX, top - growY, right + growX, bottom + growY)
    }
}

/** A circle in dp. */
data class Circle(val center: Point, val radius: Float) {
    val bounds: Rect get() = Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius)

    fun contains(point: Point): Boolean = hypot(point.x - center.x, point.y - center.y) <= radius
}
