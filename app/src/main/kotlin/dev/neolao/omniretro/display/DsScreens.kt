package dev.neolao.omniretro.display

import dev.neolao.omniretro.rom.GameSize

/** The system folder name of the Nintendo DS. */
const val DS_SYSTEM = "nds"

/** How the two Nintendo DS screens are laid out; [id] is what is stored, so it must never change. */
enum class DsLayout(
    val id: String,
) {
    STACKED("stacked"),
    SIDE_BY_SIDE("side-by-side"),
    HYBRID("hybrid"),
    ONE_SCREEN("one-screen"),
    ;

    companion object {
        fun fromId(id: String?): DsLayout? = entries.firstOrNull { it.id == id }
    }
}

/** How many times the small screen of a big + small layout fits in the big one; [id] is what is stored. */
enum class DsHybridRatio(
    val id: String,
    val factor: Int,
) {
    HALF("2", 2),
    THIRD("3", 3),
    ;

    companion object {
        fun fromId(id: String?): DsHybridRatio? = entries.firstOrNull { it.id == id }
    }
}

/** The gap between stacked screens; [id] is what is stored, [pixels] is the native size the core is asked for. */
enum class DsGap(
    val id: String,
    val pixels: Int,
) {
    NONE("0", 0),
    SMALL("16", 16),
    MEDIUM("32", 32),
    LARGE("64", 64),
    ;

    companion object {
        fun fromId(id: String?): DsGap? = entries.firstOrNull { it.id == id }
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

/** The layout chosen for one orientation and whether the two screens trade places (it has no effect on one screen). */
data class DsOrientationSetting(
    val layout: DsLayout,
    val swap: Boolean,
)

/** The layout of each orientation, with the size of the small screen and the gap the layouts that need them use. */
data class DsScreensSetting(
    val portrait: DsOrientationSetting,
    val landscape: DsOrientationSetting,
    val hybridRatio: DsHybridRatio,
    val gap: DsGap,
) {
    fun half(landscape: Boolean): DsOrientationSetting {
        if (landscape) {
            return this.landscape
        }
        return portrait
    }

    companion object {
        val DEFAULT =
            DsScreensSetting(
                portrait = DsOrientationSetting(DsLayout.STACKED, false),
                landscape = DsOrientationSetting(DsLayout.SIDE_BY_SIDE, false),
                hybridRatio = DsHybridRatio.HALF,
                gap = DsGap.NONE,
            )
    }
}

/** The stored words of the DS screens of one console, each null when missing; the legacy ones are never written. */
data class DsStoredIds(
    val portraitLayout: String?,
    val landscapeLayout: String?,
    val portraitSwap: String?,
    val landscapeSwap: String?,
    val hybridRatio: String?,
    val gap: String?,
    val legacyLayout: String?,
    val legacySwap: String?,
)

/**
 * The setting of [ids]; an unknown or missing id gives the default of its field. A console stored before the layout
 * had an orientation has one legacy layout: "automatic" (or none) is the default of each orientation, any other
 * layout and the swap are copied to both.
 */
fun dsScreensOf(ids: DsStoredIds): DsScreensSetting {
    val default = DsScreensSetting.DEFAULT
    val legacyLayout = DsLayout.fromId(ids.legacyLayout)
    val legacySwap = ids.legacySwap?.toBooleanStrictOrNull()
    val portraitLayout = DsLayout.fromId(ids.portraitLayout)
    val landscapeLayout = DsLayout.fromId(ids.landscapeLayout)
    val portraitSwap = ids.portraitSwap?.toBooleanStrictOrNull()
    val landscapeSwap = ids.landscapeSwap?.toBooleanStrictOrNull()
    val portrait =
        DsOrientationSetting(
            layout = portraitLayout ?: legacyLayout ?: default.portrait.layout,
            swap = portraitSwap ?: legacySwap ?: default.portrait.swap,
        )
    val landscape =
        DsOrientationSetting(
            layout = landscapeLayout ?: legacyLayout ?: default.landscape.layout,
            swap = landscapeSwap ?: legacySwap ?: default.landscape.swap,
        )
    return DsScreensSetting(
        portrait = portrait,
        landscape = landscape,
        hybridRatio = DsHybridRatio.fromId(ids.hybridRatio) ?: default.hybridRatio,
        gap = DsGap.fromId(ids.gap) ?: default.gap,
    )
}

/** The layout in force: the setting resolved with the orientation and, on one screen, the screen shown. */
sealed class DsView {
    abstract val layout: DsLayout

    data class Stacked(
        val swap: Boolean,
        val gap: DsGap,
    ) : DsView() {
        override val layout get() = DsLayout.STACKED
    }

    data class SideBySide(
        val swap: Boolean,
    ) : DsView() {
        override val layout get() = DsLayout.SIDE_BY_SIDE
    }

    /** [big] is the screen drawn large, the other one is drawn small beside it. */
    data class Hybrid(
        val big: DsScreen,
        val ratio: DsHybridRatio,
    ) : DsView() {
        override val layout get() = DsLayout.HYBRID
    }

    data class OneScreen(
        val shown: DsScreen,
    ) : DsView() {
        override val layout get() = DsLayout.ONE_SCREEN
    }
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
): DsView {
    val half = setting.half(landscape)
    return when (half.layout) {
        DsLayout.STACKED -> DsView.Stacked(half.swap, setting.gap)
        DsLayout.SIDE_BY_SIDE -> DsView.SideBySide(half.swap)
        DsLayout.HYBRID -> DsView.Hybrid(bigScreen(half.swap), setting.hybridRatio)
        DsLayout.ONE_SCREEN -> DsView.OneScreen(shown)
    }
}

private fun bigScreen(swap: Boolean): DsScreen {
    if (swap) {
        return DsScreen.BOTTOM
    }
    return DsScreen.TOP
}

/**
 * Every option the app owns, each time, so a change of view never leaves a stale value in the core: the gap only
 * counts for a stacked view and the size of the small screen only for a big and small one.
 */
fun coreOptions(view: DsView): Map<String, String> =
    mapOf(
        LAYOUT_COUNT_KEY to "1",
        LAYOUT_KEY to layoutValue(view),
        GAP_KEY to gapOf(view).pixels.toString(),
        HYBRID_RATIO_KEY to ratioOf(view).id,
        HYBRID_SMALL_KEY to "one",
    )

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
private const val GAP_KEY = "melonds_screen_gap"
private const val HYBRID_RATIO_KEY = "melonds_hybrid_ratio"
private const val HYBRID_SMALL_KEY = "melonds_hybrid_small_screen"

private const val SCREEN_WIDTH = 256
private const val SCREEN_HEIGHT = 192

private fun layoutValue(view: DsView): String =
    when (view) {
        is DsView.Stacked -> if (view.swap) "bottom-top" else "top-bottom"
        is DsView.SideBySide -> if (view.swap) "right-left" else "left-right"
        is DsView.Hybrid -> if (view.big == DsScreen.TOP) "hybrid-top" else "hybrid-bottom"
        is DsView.OneScreen -> if (view.shown == DsScreen.TOP) "top" else "bottom"
    }

private fun gapOf(view: DsView): DsGap {
    if (view is DsView.Stacked) {
        return view.gap
    }
    return DsGap.NONE
}

private fun ratioOf(view: DsView): DsHybridRatio {
    if (view is DsView.Hybrid) {
        return view.ratio
    }
    return DsScreensSetting.DEFAULT.hybridRatio
}

/** The native size of the picture the core draws for [view]. */
fun gameSize(view: DsView): GameSize =
    when (view) {
        is DsView.Stacked -> GameSize(SCREEN_WIDTH, 2 * SCREEN_HEIGHT + view.gap.pixels)
        is DsView.SideBySide -> GameSize(2 * SCREEN_WIDTH, SCREEN_HEIGHT)
        // The big screen is [ratio] times a screen; the small one sits beside it.
        is DsView.Hybrid -> GameSize(SCREEN_WIDTH * (view.ratio.factor + 1), SCREEN_HEIGHT * view.ratio.factor)
        is DsView.OneScreen -> GameSize(SCREEN_WIDTH, SCREEN_HEIGHT)
    }

/** The lower, touch screen in the picture of [view]; null when only the top screen is shown. */
fun touchArea(view: DsView): PictureArea? =
    when (view) {
        is DsView.Stacked -> stackedTouchArea(view)
        is DsView.SideBySide -> if (view.swap) PictureArea(0f, 0f, 0.5f, 1f) else PictureArea(0.5f, 0f, 1f, 1f)
        is DsView.Hybrid -> hybridTouchArea(view)
        is DsView.OneScreen -> if (view.shown == DsScreen.TOP) null else PictureArea(0f, 0f, 1f, 1f)
    }

private fun stackedTouchArea(view: DsView.Stacked): PictureArea {
    val height = (2 * SCREEN_HEIGHT + view.gap.pixels).toFloat()
    if (view.swap) {
        return PictureArea(0f, 0f, 1f, SCREEN_HEIGHT / height)
    }
    return PictureArea(0f, (SCREEN_HEIGHT + view.gap.pixels) / height, 1f, 1f)
}

/** The lower screen is the small one when the top screen is big (in the lower right slot), else it is the big one. */
private fun hybridTouchArea(view: DsView.Hybrid): PictureArea {
    val ratio = view.ratio.factor.toFloat()
    val bigShare = ratio / (ratio + 1)
    if (view.big == DsScreen.TOP) {
        return PictureArea(bigShare, (ratio - 1) / ratio, 1f, 1f)
    }
    return PictureArea(0f, 0f, bigShare, 1f)
}
