package dev.neolao.omniretro.touch

/** The face controls of the arcade pad and the RetroPad id the core declares for each. */
private val FACE_BUTTON_IDS =
    mapOf<TouchControl.Default, Int>(
        TouchControl.B to 0,
        TouchControl.Y to 1,
        TouchControl.A to 8,
        TouchControl.X to 9,
        TouchControl.L to 10,
        TouchControl.R to 11,
    )

/** The face controls to hide for a core that [declared] these RetroPad ids; none when it declared no face button. */
fun faceButtonsToHide(declared: Set<Int>): Set<TouchControl.Default> {
    if (FACE_BUTTON_IDS.values.none { it in declared }) {
        return emptySet()
    }
    return FACE_BUTTON_IDS.filterValues { it !in declared }.keys
}

/** This layout with the default [controls] hidden, the others unmoved. */
fun CustomLayout.hidingAll(controls: Set<TouchControl.Default>): CustomLayout =
    CustomLayout(spots - controls, hidden + controls)
