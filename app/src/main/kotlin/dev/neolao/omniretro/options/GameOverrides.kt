package dev.neolao.omniretro.options

import dev.neolao.omniretro.display.AspectRatio
import dev.neolao.omniretro.display.ConsoleHeld
import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.display.DsGap
import dev.neolao.omniretro.display.DsHybridRatio
import dev.neolao.omniretro.display.DsLayout
import dev.neolao.omniretro.display.DsOrientationSetting
import dev.neolao.omniretro.display.DsScreensSetting
import dev.neolao.omniretro.display.Filter
import dev.neolao.omniretro.display.HdQuality
import dev.neolao.omniretro.display.PicturePosition

/** The layout and swap one game sets for one orientation; a null field follows the console. */
data class DsOrientationOverride(
    val layout: DsLayout?,
    val swap: Boolean?,
) {
    fun over(system: DsOrientationSetting): DsOrientationSetting =
        DsOrientationSetting(layout ?: system.layout, swap ?: system.swap)

    /** This override with the fields [top] sets on top. */
    fun onTop(top: DsOrientationOverride): DsOrientationOverride =
        DsOrientationOverride(top.layout ?: layout, top.swap ?: swap)

    companion object {
        val NONE = DsOrientationOverride(null, null)
    }
}

/** The Nintendo DS screens one game sets itself; a null field follows the console. */
data class DsOverrides(
    val portrait: DsOrientationOverride,
    val landscape: DsOrientationOverride,
    val hybridRatio: DsHybridRatio?,
    val gap: DsGap?,
) {
    fun half(landscape: Boolean): DsOrientationOverride {
        if (landscape) {
            return this.landscape
        }
        return portrait
    }

    fun withHalf(
        landscape: Boolean,
        half: DsOrientationOverride,
    ): DsOverrides {
        if (landscape) {
            return copy(landscape = half)
        }
        return copy(portrait = half)
    }

    /** The console [system] screens with this game's own fields on top. */
    fun over(system: DsScreensSetting): DsScreensSetting =
        DsScreensSetting(
            portrait = portrait.over(system.portrait),
            landscape = landscape.over(system.landscape),
            hybridRatio = hybridRatio ?: system.hybridRatio,
            gap = gap ?: system.gap,
        )

    /** These overrides with the fields [top] sets on top. */
    fun onTop(top: DsOverrides): DsOverrides =
        DsOverrides(
            portrait = portrait.onTop(top.portrait),
            landscape = landscape.onTop(top.landscape),
            hybridRatio = top.hybridRatio ?: hybridRatio,
            gap = top.gap ?: gap,
        )

    companion object {
        val NONE = DsOverrides(DsOrientationOverride.NONE, DsOrientationOverride.NONE, null, null)

        /**
         * The overrides of a game stored before the layout had an orientation: its layout (none for "automatic",
         * which followed the orientation, or an unknown id) and swap apply to both.
         */
        fun legacy(
            layout: DsLayout?,
            swap: Boolean?,
        ): DsOverrides {
            val both = DsOrientationOverride(layout, swap)
            return DsOverrides(both, both, null, null)
        }
    }
}

/**
 * The display fields one game sets itself; a null field follows the system. [consoleHeld] is the way a WonderSwan game
 * is held: it has no system value, horizontally is what a game that never chose has.
 */
data class DisplayOverrides(
    val filter: Filter?,
    val hdMode: Boolean?,
    val hdQuality: HdQuality?,
    val aspect: AspectRatio?,
    val integerScaling: Boolean?,
    val ds: DsOverrides,
    val sideBands: Boolean?,
    val sideBandWidth: Int?,
    val picturePosition: PicturePosition?,
    val consoleHeld: ConsoleHeld,
) {
    /** The [system] display with this game's own fields on top. */
    fun over(system: DisplaySettings): DisplaySettings {
        val chosenFilter = filter ?: system.filter
        val chosenHdMode = hdMode ?: system.hdMode
        val chosenQuality = hdQuality ?: system.hdQuality
        val chosenAspect = aspect ?: system.aspect
        val chosenInteger = integerScaling ?: system.integerScaling
        val chosenScreens = ds.over(system.dsScreens)
        val chosenBands = sideBands ?: system.sideBands
        val chosenBandWidth = sideBandWidth ?: system.sideBandWidth
        val chosenPosition = picturePosition ?: system.picturePosition
        return DisplaySettings(
            chosenFilter,
            chosenHdMode,
            chosenQuality,
            chosenAspect,
            chosenInteger,
            chosenScreens,
            chosenBands,
            chosenBandWidth,
            chosenPosition,
        )
    }

    companion object {
        val NONE =
            DisplayOverrides(null, null, null, null, null, DsOverrides.NONE, null, null, null, ConsoleHeld.HORIZONTALLY)
    }
}

/** What one game sets itself: core option values, display fields, the tilt and the adapter for players 3 and 4. Everything else follows the system. */
data class GameOverrides(
    val options: Map<String, String>,
    val display: DisplayOverrides,
    val tilt: TiltSetting = TiltSetting.OFF,
    val multitap: Multitap = Multitap.NONE,
) {
    companion object {
        val NONE = GameOverrides(emptyMap(), DisplayOverrides.NONE)
    }
}
