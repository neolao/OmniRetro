package dev.neolao.omniretro.display

/** The picture filter; [id] is what is stored, so it must never change. */
enum class Filter(val id: String) {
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
enum class HdQuality(val id: String) {
    Low("low"),
    Medium("medium"),
    High("high"),
    ;

    companion object {
        fun fromId(id: String?): HdQuality? = entries.firstOrNull { it.id == id }
    }
}

/** How a system's picture is drawn. HD mode, when on, replaces [filter]. */
data class DisplaySettings(val filter: Filter, val hdMode: Boolean, val hdQuality: HdQuality) {
    companion object {
        val DEFAULT = DisplaySettings(Filter.Auto, false, HdQuality.Medium)
    }
}

/** The settings of the stored ids; an unknown or missing id gives the default of its field. */
fun displaySettingsOf(
    filterId: String?,
    hdMode: Boolean,
    qualityId: String?,
): DisplaySettings =
    DisplaySettings(
        filter = Filter.fromId(filterId) ?: DisplaySettings.DEFAULT.filter,
        hdMode = hdMode,
        hdQuality = HdQuality.fromId(qualityId) ?: DisplaySettings.DEFAULT.hdQuality,
    )
