package dev.neolao.omniretro.display

import dev.neolao.omniretro.rom.ScreenKind
import dev.neolao.omniretro.rom.screenOf

/** The picture filter; [id] is what is stored, so it must never change. */
enum class Filter(
    val id: String,
) {
    Auto("auto"),
    Sharp("sharp"),
    Smooth("smooth"),
    Lcd("lcd"),
    Crt("crt"),
    ;

    companion object {
        fun fromId(id: String?): Filter? = entries.firstOrNull { it.id == id }
    }
}

/** The HD mode quality; [id] is what is stored, so it must never change. */
enum class HdQuality(
    val id: String,
) {
    Low("low"),
    Medium("medium"),
    High("high"),
    ;

    companion object {
        fun fromId(id: String?): HdQuality? = entries.firstOrNull { it.id == id }
    }
}

/** The picture's aspect ratio; [id] is what is stored, so it must never change. Stretch fills the game area. */
enum class AspectRatio(
    val id: String,
) {
    Original("original"),
    FourThree("4:3"),
    SixteenNine("16:9"),
    Stretch("stretch"),
    ;

    companion object {
        fun fromId(id: String?): AspectRatio? = entries.firstOrNull { it.id == id }
    }
}

/** Where the picture sits in its slot, vertically; [id] is what is stored, so it must never change. */
enum class PicturePosition(
    val id: String,
) {
    Centred("centred"),
    Top("top"),
    Bottom("bottom"),
    ;

    companion object {
        fun fromId(id: String?): PicturePosition? = entries.firstOrNull { it.id == id }
    }
}

const val MIN_BAND_PERCENT = 5
const val MAX_BAND_PERCENT = 30
const val DEFAULT_BAND_PERCENT = 15

/**
 * How a system's picture is drawn. HD mode, when on, replaces [filter]. [integerScaling] makes the picture a whole
 * multiple of the game's size. [dsScreens] only matters to the Nintendo DS. [sideBands], when on, keeps the picture
 * out of a band on each side of the screen, each [sideBandWidth] percent of the width; only in landscape with touch
 * controls shown. [picturePosition] puts the picture at the top, middle or bottom of its slot.
 */
data class DisplaySettings(
    val filter: Filter,
    val hdMode: Boolean,
    val hdQuality: HdQuality,
    val aspect: AspectRatio,
    val integerScaling: Boolean,
    val dsScreens: DsScreensSetting,
    val sideBands: Boolean,
    val sideBandWidth: Int,
    val picturePosition: PicturePosition = PicturePosition.Centred,
) {
    companion object {
        val DEFAULT =
            DisplaySettings(
                Filter.Auto,
                false,
                HdQuality.Medium,
                AspectRatio.Original,
                false,
                DsScreensSetting.DEFAULT,
                false,
                DEFAULT_BAND_PERCENT,
            )
    }
}

/** [percent] brought into the range of a side band's width. */
fun clampBandWidth(percent: Int): Int = percent.coerceIn(MIN_BAND_PERCENT, MAX_BAND_PERCENT)

/** What [system] shows until the user chooses: the original shape of the picture, 4:3 for a television. */
fun defaultDisplayOf(system: String): DisplaySettings {
    if (screenOf(system) == ScreenKind.Television) {
        return DisplaySettings.DEFAULT.copy(aspect = AspectRatio.FourThree)
    }
    return DisplaySettings.DEFAULT
}

/** The settings of the stored ids; an unknown or missing id gives the default of its field for [system]. */
fun displaySettingsOf(
    system: String,
    filterId: String?,
    hdMode: Boolean,
    qualityId: String?,
    aspectId: String?,
    integerScaling: Boolean,
    dsScreens: DsScreensSetting,
    sideBands: Boolean,
    sideBandWidth: Int?,
    positionId: String?,
): DisplaySettings {
    val default = defaultDisplayOf(system)
    return DisplaySettings(
        filter = Filter.fromId(filterId) ?: default.filter,
        hdMode = hdMode,
        hdQuality = HdQuality.fromId(qualityId) ?: default.hdQuality,
        aspect = AspectRatio.fromId(aspectId) ?: default.aspect,
        integerScaling = integerScaling,
        dsScreens = dsScreens,
        sideBands = sideBands,
        sideBandWidth = sideBandWidth?.let(::clampBandWidth) ?: default.sideBandWidth,
        picturePosition = PicturePosition.fromId(positionId) ?: default.picturePosition,
    )
}
