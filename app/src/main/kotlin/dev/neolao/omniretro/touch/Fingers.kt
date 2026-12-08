package dev.neolao.omniretro.touch

/** The finger of a pointer at ([x], [y]) in px; [onControl] is asked (with the point in dp) only when it just went down. */
fun fingerOf(
    id: Long,
    x: Float,
    y: Float,
    density: Float,
    pressed: Boolean,
    previousPressed: Boolean,
    onControl: (Point) -> Boolean,
): Finger {
    val point = Point(x / density, y / density)
    val justPressed = pressed && !previousPressed
    var onAControl = false
    if (justPressed) {
        onAControl = onControl(point)
    }
    return Finger(id, point, pressed, justPressed, onAControl)
}

/** Where the pressed [fingers] press controls. */
fun controlPoints(fingers: List<Finger>): List<Point> = fingers.filter { it.pressed }.map { it.point }

/** The actions held after this event: one already held stays while touched, a new one needs a finger that just went down. */
fun nextActions(
    placement: TouchPlacement,
    fingers: List<Finger>,
    held: Set<TouchAction>,
): Set<TouchAction> {
    val touched = touchedActions(placement, fingers.filter { it.pressed }.map { it.point })
    val fresh = touchedActions(placement, fingers.filter { it.justPressed }.map { it.point })
    return touched.filter { it in held || it in fresh }.toSet()
}
