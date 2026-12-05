package dev.neolao.omniretro.display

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

/**
 * How a system's picture is drawn. HD mode, when on, replaces [filter]. [integerScaling] makes the picture a whole
 * multiple of the game's size.
 */
data class DisplaySettings(
    val filter: Filter,
    val hdMode: Boolean,
    val hdQuality: HdQuality,
    val aspect: AspectRatio,
    val integerScaling: Boolean,
) {
    companion object {
        val DEFAULT = DisplaySettings(Filter.Auto, false, HdQuality.Medium, AspectRatio.Original, false)
    }
}

/** The settings of the stored ids; an unknown or missing id gives the default of its field. */
fun displaySettingsOf(
    filterId: String?,
    hdMode: Boolean,
    qualityId: String?,
    aspectId: String?,
    integerScaling: Boolean,
): DisplaySettings =
    DisplaySettings(
        filter = Filter.fromId(filterId) ?: DisplaySettings.DEFAULT.filter,
        hdMode = hdMode,
        hdQuality = HdQuality.fromId(qualityId) ?: DisplaySettings.DEFAULT.hdQuality,
        aspect = AspectRatio.fromId(aspectId) ?: DisplaySettings.DEFAULT.aspect,
        integerScaling = integerScaling,
    )
