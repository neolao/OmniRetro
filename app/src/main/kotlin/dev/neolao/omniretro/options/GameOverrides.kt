package dev.neolao.omniretro.options

import dev.neolao.omniretro.display.AspectRatio
import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.display.DsLayout
import dev.neolao.omniretro.display.DsScreensSetting
import dev.neolao.omniretro.display.Filter
import dev.neolao.omniretro.display.HdQuality

/** The display fields one game sets itself; a null field follows the system. */
data class DisplayOverrides(
    val filter: Filter?,
    val hdMode: Boolean?,
    val hdQuality: HdQuality?,
    val aspect: AspectRatio?,
    val integerScaling: Boolean?,
    val dsLayout: DsLayout?,
    val dsSwap: Boolean?,
) {
    /** The [system] display with this game's own fields on top. */
    fun over(system: DisplaySettings): DisplaySettings {
        val chosenFilter = filter ?: system.filter
        val chosenHdMode = hdMode ?: system.hdMode
        val chosenQuality = hdQuality ?: system.hdQuality
        val chosenAspect = aspect ?: system.aspect
        val chosenInteger = integerScaling ?: system.integerScaling
        val chosenScreens = DsScreensSetting(dsLayout ?: system.dsScreens.layout, dsSwap ?: system.dsScreens.swap)
        return DisplaySettings(chosenFilter, chosenHdMode, chosenQuality, chosenAspect, chosenInteger, chosenScreens)
    }

    companion object {
        val NONE = DisplayOverrides(null, null, null, null, null, null, null)
    }
}

/** What one game sets itself: core option values and display fields. Everything else follows the system. */
data class GameOverrides(
    val options: Map<String, String>,
    val display: DisplayOverrides,
) {
    companion object {
        val NONE = GameOverrides(emptyMap(), DisplayOverrides.NONE)
    }
}
