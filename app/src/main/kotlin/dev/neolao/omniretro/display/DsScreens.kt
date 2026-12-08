package dev.neolao.omniretro.display

import dev.neolao.omniretro.rom.GameSize

/** The system folder name of the Nintendo DS. */
const val DS_SYSTEM = "nds"

/** How the two Nintendo DS screens are laid out; [id] is what is stored, so it must never change. */
enum class DsLayout(
    val id: String,
) {
    AUTOMATIC("automatic"),
    STACKED("stacked"),
    SIDE_BY_SIDE("side-by-side"),
    ONE_SCREEN("one-screen"),
    ;

    companion object {
        fun fromId(id: String?): DsLayout? = entries.firstOrNull { it.id == id }
    }
}

/** The screen a one screen layout shows; [id] is what is stored, so it must never change. */
enum class DsScreen(
    val id: String,
) {
    TOP("top"),
    BOTTOM("bottom"),
}

/** The screen shown after a switch. */
fun DsScreen.other(): DsScreen {
    if (this == DsScreen.TOP) {
        return DsScreen.BOTTOM
    }
    return DsScreen.TOP
}

/** The screen stored as [id]; the top one for a missing or unknown id. */
fun dsScreenOf(id: String?): DsScreen = DsScreen.entries.firstOrNull { it.id == id } ?: DsScreen.TOP

/** The chosen layout and whether the two screens trade places (it has no effect on one screen). */
data class DsScreensSetting(
    val layout: DsLayout,
    val swap: Boolean,
) {
    companion object {
        val DEFAULT = DsScreensSetting(DsLayout.AUTOMATIC, false)
    }
}

/** The layout in force: the setting resolved with the orientation and, on one screen, the screen shown. */
sealed class DsView {
    data class Stacked(
        val swap: Boolean,
    ) : DsView()

    data class SideBySide(
        val swap: Boolean,
    ) : DsView()

    data class OneScreen(
        val shown: DsScreen,
    ) : DsView()
}

/** A part of the picture as fractions of its width and height. */
data class PictureArea(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

/** The layout [setting] gives in portrait or [landscape]; [shown] is the screen of a one screen layout. */
fun resolve(
    setting: DsScreensSetting,
    landscape: Boolean,
    shown: DsScreen,
): DsView =
    when (setting.layout) {
        DsLayout.STACKED -> DsView.Stacked(setting.swap)
        DsLayout.SIDE_BY_SIDE -> DsView.SideBySide(setting.swap)
        DsLayout.ONE_SCREEN -> DsView.OneScreen(shown)
        DsLayout.AUTOMATIC -> automatic(setting.swap, landscape)
    }

private fun automatic(
    swap: Boolean,
    landscape: Boolean,
): DsView {
    if (landscape) {
        return DsView.SideBySide(swap)
    }
    return DsView.Stacked(swap)
}

/** The core options that draw [view]; the core is told one layout only. */
fun coreOptions(view: DsView): Map<String, String> = mapOf(LAYOUT_COUNT_KEY to "1", LAYOUT_KEY to layoutValue(view))

/** The options of [to] the core does not have yet, given it was told those of [from] (none when null). */
fun dsOptionChanges(
    from: DsView?,
    to: DsView,
): Map<String, String> {
    if (from == null) {
        return coreOptions(to)
    }
    val before = coreOptions(from)
    return coreOptions(to).filter { (key, value) -> before[key] != value }
}

private const val LAYOUT_COUNT_KEY = "melonds_number_of_screen_layouts"
private const val LAYOUT_KEY = "melonds_screen_layout1"

private fun layoutValue(view: DsView): String =
    when (view) {
        is DsView.Stacked -> if (view.swap) "bottom-top" else "top-bottom"
        is DsView.SideBySide -> if (view.swap) "right-left" else "left-right"
        is DsView.OneScreen -> if (view.shown == DsScreen.TOP) "top" else "bottom"
    }

/** The native size of the picture the core draws for [view]. */
fun gameSize(view: DsView): GameSize =
    when (view) {
        is DsView.Stacked -> GameSize(256, 384)
        is DsView.SideBySide -> GameSize(512, 192)
        is DsView.OneScreen -> GameSize(256, 192)
    }

/** The lower, touch screen in the picture of [view]; null when only the top screen is shown. */
fun touchArea(view: DsView): PictureArea? =
    when (view) {
        is DsView.Stacked -> if (view.swap) PictureArea(0f, 0f, 1f, 0.5f) else PictureArea(0f, 0.5f, 1f, 1f)
        is DsView.SideBySide -> if (view.swap) PictureArea(0f, 0f, 0.5f, 1f) else PictureArea(0.5f, 0f, 1f, 1f)
        is DsView.OneScreen -> if (view.shown == DsScreen.TOP) null else PictureArea(0f, 0f, 1f, 1f)
    }
