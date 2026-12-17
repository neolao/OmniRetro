package dev.neolao.omniretro.game

import dev.neolao.omniretro.ui.WIDE_WINDOW_DP

enum class PauseEntry {
    Resume,
    FastForward,
    QuickSave,
    QuickLoad,
    SaveSlot,
    LoadSlot,
    SwitchScreen,
    ChangeDisc,
    Display,
    GameOptions,
    TouchControls,
    TouchProfile,
    Restart,
    Quit,
}

/**
 * The menu entries in groups: Resume; fast forward and states; settings (the touch profile only when [hasProfiles],
 * the screen switch only when [oneScreen], the disc change only from two discs, [discCount]); Restart and Quit.
 */
fun pauseGroups(
    hasProfiles: Boolean,
    oneScreen: Boolean,
    discCount: Int,
): List<List<PauseEntry>> {
    val settings = mutableListOf<PauseEntry>()
    if (oneScreen) {
        settings.add(PauseEntry.SwitchScreen)
    }
    if (discCount >= 2) {
        settings.add(PauseEntry.ChangeDisc)
    }
    settings.addAll(listOf(PauseEntry.Display, PauseEntry.GameOptions, PauseEntry.TouchControls))
    if (hasProfiles) {
        settings.add(PauseEntry.TouchProfile)
    }
    return listOf(
        listOf(PauseEntry.Resume),
        listOf(
            PauseEntry.FastForward,
            PauseEntry.QuickSave,
            PauseEntry.QuickLoad,
            PauseEntry.SaveSlot,
            PauseEntry.LoadSlot,
        ),
        settings,
        listOf(PauseEntry.Restart, PauseEntry.Quit),
    )
}

/**
 * How many columns the groups are laid out in: all side by side on a landscape or [WIDE_WINDOW_DP] wide window, else
 * one; one too when a size is not positive.
 */
fun pauseColumns(
    widthDp: Float,
    heightDp: Float,
    groupCount: Int,
): Int {
    if (widthDp <= 0f || heightDp <= 0f) {
        return 1
    }
    if (widthDp > heightDp || widthDp >= WIDE_WINDOW_DP) {
        return groupCount
    }
    return 1
}
