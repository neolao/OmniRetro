package dev.neolao.omniretro.game

import dev.neolao.omniretro.state.StateKind
import dev.neolao.omniretro.ui.WIDE_WINDOW_DP

/** The entries of the pause menu; one that acts on the core or resumes the game [needsIdleCore]: it is refused while a pause action runs. */
enum class PauseEntry(
    val needsIdleCore: Boolean = false,
) {
    Resume(needsIdleCore = true),
    FastForward(needsIdleCore = true),
    QuickSave(needsIdleCore = true),
    QuickLoad(needsIdleCore = true),
    SaveSlot(needsIdleCore = true),
    LoadSlot(needsIdleCore = true),
    SwitchScreen,
    ChangeDisc(needsIdleCore = true),
    Display,
    GameOptions,
    TouchControls,
    TouchProfile,
    RecalibrateTilt(needsIdleCore = true),
    Restart(needsIdleCore = true),
    Quit(needsIdleCore = true),
}

/** The pause action running: [slot] is the number of the state slot it works on. */
data class PauseWork(
    val entry: PauseEntry,
    val slot: Int? = null,
)

enum class EntryAvailability { Ready, Busy, Refused }

/** The work of saving the state [kind]. */
fun saveWork(kind: StateKind): PauseWork {
    if (kind is StateKind.Slot) {
        return PauseWork(PauseEntry.SaveSlot, kind.number)
    }
    return PauseWork(PauseEntry.QuickSave)
}

/** The work of loading the state [kind]. */
fun loadWork(kind: StateKind): PauseWork {
    if (kind is StateKind.Slot) {
        return PauseWork(PauseEntry.LoadSlot, kind.number)
    }
    return PauseWork(PauseEntry.QuickLoad)
}

/** [entry] while [work] runs: Busy when it is the work, Refused when it needs the idle core, else Ready. */
fun availability(
    entry: PauseEntry,
    work: PauseWork?,
): EntryAvailability {
    if (work == null || !entry.needsIdleCore) {
        return EntryAvailability.Ready
    }
    if (work.entry == entry) {
        return EntryAvailability.Busy
    }
    return EntryAvailability.Refused
}

/** The slot [number] of [mode] while [work] runs: Busy when it is the one being worked on. */
fun slotAvailability(
    mode: SlotMode,
    number: Int,
    work: PauseWork?,
): EntryAvailability {
    if (work == null) {
        return EntryAvailability.Ready
    }
    var own = loadWork(StateKind.Slot(number))
    if (mode == SlotMode.Save) {
        own = saveWork(StateKind.Slot(number))
    }
    if (work == own) {
        return EntryAvailability.Busy
    }
    return EntryAvailability.Refused
}

/**
 * The menu entries in groups: Resume; fast forward and states; settings (the touch profile only when [hasProfiles],
 * the screen switch only when [oneScreen], the disc change only from two discs, [discCount]; the tilt recalibration only when [canRecalibrateTilt]; without [touchControls], on a television, none of the touch entries); Restart and Quit.
 */
fun pauseGroups(
    hasProfiles: Boolean,
    oneScreen: Boolean,
    discCount: Int,
    canRecalibrateTilt: Boolean,
    touchControls: Boolean,
): List<List<PauseEntry>> {
    val settings = mutableListOf<PauseEntry>()
    if (oneScreen) {
        settings.add(PauseEntry.SwitchScreen)
    }
    if (discCount >= 2) {
        settings.add(PauseEntry.ChangeDisc)
    }
    settings.addAll(listOf(PauseEntry.Display, PauseEntry.GameOptions))
    if (touchControls) {
        settings.add(PauseEntry.TouchControls)
        if (hasProfiles) {
            settings.add(PauseEntry.TouchProfile)
        }
        if (canRecalibrateTilt) {
            settings.add(PauseEntry.RecalibrateTilt)
        }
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
