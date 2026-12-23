package dev.neolao.omniretro.touch

import dev.neolao.omniretro.display.DsLayout
import dev.neolao.omniretro.display.DsScreensSetting

/**
 * What [layout] takes from [former], the profiles saved when every Nintendo DS screen layout shared them: each touch
 * layout goes only where it was most likely made. One holding a Switch screen button could only be made in One large
 * screen; any other goes to the default screen layout of its orientation (ADR 047). Null for the other screen layouts.
 */
fun formerDsProfilesFor(
    layout: DsLayout,
    landscape: Boolean,
    former: TouchProfileSet,
): TouchProfileSet? {
    if (layout == DsLayout.ONE_SCREEN) {
        return former.keepingLayouts { it.holdsScreenButton() }
    }
    if (layout == DsScreensSetting.DEFAULT.half(landscape).layout) {
        return former.keepingLayouts { !it.holdsScreenButton() }
    }
    return null
}

private fun CustomLayout.holdsScreenButton(): Boolean =
    spots.keys.any { it is TouchControl.Action && it.action == TouchAction.Screen }
