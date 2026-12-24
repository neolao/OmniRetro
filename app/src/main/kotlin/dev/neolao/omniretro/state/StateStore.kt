package dev.neolao.omniretro.state

import dev.neolao.omniretro.folder.Folder
import dev.neolao.omniretro.save.STATE_EXTENSION
import dev.neolao.omniretro.save.SaveRead
import dev.neolao.omniretro.save.SaveWrite
import dev.neolao.omniretro.save.StateDeletion
import dev.neolao.omniretro.save.deleteStateFile
import dev.neolao.omniretro.save.readSave
import dev.neolao.omniretro.save.writeSave
import java.io.IOException

/** How many numbered slots a game has. */
const val STATE_SLOT_COUNT = 4

sealed interface StateKind {
    data class Slot(
        val number: Int,
    ) : StateKind {
        init {
            require(number in 1..STATE_SLOT_COUNT) { "No slot $number" }
        }
    }

    data object Quick : StateKind

    data object Auto : StateKind
}

sealed interface StateRead {
    data class Loaded(
        val file: StateFile,
    ) : StateRead

    data object Missing : StateRead

    /** The file exists but cannot be read or decoded: it must never be treated as [Missing]. */
    data class Unreadable(
        val cause: Exception,
    ) : StateRead

    /** The file was written by another built-in core, [coreName]: kept, never loaded. */
    data class OtherCore(
        val coreName: String,
    ) : StateRead
}

/** `<gameName>.slot<N>.omstate`, `<gameName>.quick.omstate` or `<gameName>.auto.omstate`. */
fun stateFileName(
    gameName: String,
    kind: StateKind,
): String {
    val label =
        when (kind) {
            is StateKind.Slot -> "slot${kind.number}"
            StateKind.Quick -> "quick"
            StateKind.Auto -> "auto"
        }
    return "$gameName.$label$STATE_EXTENSION"
}

fun readState(
    dir: Folder,
    gameName: String,
    kind: StateKind,
): StateRead {
    val read = readSave(dir, stateFileName(gameName, kind))
    if (read is SaveRead.Missing) {
        return StateRead.Missing
    }
    if (read is SaveRead.Unreadable) {
        return StateRead.Unreadable(read.cause)
    }
    val decoded = decodeStateFile((read as SaveRead.Loaded).bytes)
    if (decoded is StateDecode.Invalid) {
        return StateRead.Unreadable(IOException("Not a valid state: ${decoded.reason}"))
    }
    return StateRead.Loaded((decoded as StateDecode.Valid).file)
}

/** What a list shows of one state file: [Present] carries no emulator state, only what a row needs. */
sealed interface StateListing {
    data class Present(
        val summary: StateSummary,
    ) : StateListing

    data object Missing : StateListing

    /** The file exists but cannot be read, decoded, or loaded by this core: it must never be treated as [Missing]. */
    data class Unreadable(
        val cause: Exception,
    ) : StateListing

    /** The file was written by another built-in core, [coreName]: occupied, never loaded. */
    data class OtherCore(
        val coreName: String,
    ) : StateListing
}

/** [kind] as a list shows it: a state of a core other than [coreId] is [StateListing.OtherCore] or unreadable. The state itself is not kept. */
fun listState(
    dir: Folder,
    gameName: String,
    kind: StateKind,
    coreId: String,
): StateListing {
    val read = readSave(dir, stateFileName(gameName, kind))
    if (read is SaveRead.Missing) {
        return StateListing.Missing
    }
    if (read is SaveRead.Unreadable) {
        return StateListing.Unreadable(read.cause)
    }
    val decoded = decodeStateSummary((read as SaveRead.Loaded).bytes)
    if (decoded is StateSummaryDecode.Invalid) {
        return StateListing.Unreadable(IOException("Not a valid state: ${decoded.reason}"))
    }
    val summary = (decoded as StateSummaryDecode.Valid).summary
    if (summary.coreId != coreId) {
        val other = otherCoreNameOf(summary.coreId, coreId)
        if (other != null) {
            return StateListing.OtherCore(other)
        }
        return StateListing.Unreadable(IOException("State of core ${summary.coreId}, not $coreId"))
    }
    return StateListing.Present(summary)
}

fun writeState(
    dir: Folder,
    gameName: String,
    kind: StateKind,
    file: StateFile,
): SaveWrite = writeSave(dir, stateFileName(gameName, kind), encodeStateFile(file))

/** The numbered slots 1..[STATE_SLOT_COUNT], found by exact name: conflict copies and scratch files are never read. */
fun listSlots(
    dir: Folder,
    gameName: String,
    coreId: String,
): List<StateListing> = (1..STATE_SLOT_COUNT).map { listState(dir, gameName, StateKind.Slot(it), coreId) }

/** One of a game's six states with what its file holds. */
data class ListedState(
    val kind: StateKind,
    val listing: StateListing,
)

/** Slots 1..[STATE_SLOT_COUNT], then quick, then auto; a state of a core other than [coreId] is [StateListing.OtherCore] or unreadable. */
fun listStates(
    dir: Folder,
    gameName: String,
    coreId: String,
): List<ListedState> {
    val kinds = (1..STATE_SLOT_COUNT).map { StateKind.Slot(it) } + StateKind.Quick + StateKind.Auto
    return kinds.map { ListedState(it, listState(dir, gameName, it, coreId)) }
}

/** [read] unless it is a state written by a core other than [coreId], which cannot be loaded. */
fun checkedCore(
    read: StateRead,
    coreId: String,
): StateRead {
    if (read is StateRead.Loaded && read.file.coreId != coreId) {
        val other = otherCoreNameOf(read.file.coreId, coreId)
        if (other != null) {
            return StateRead.OtherCore(other)
        }
        return StateRead.Unreadable(IOException("State of core ${read.file.coreId}, not $coreId"))
    }
    return read
}

fun deleteState(
    dir: Folder,
    gameName: String,
    kind: StateKind,
): StateDeletion = deleteStateFile(dir, stateFileName(gameName, kind))

sealed interface ResumeDecision {
    /** The switch is off or there is no autosave: load the save RAM as usual. */
    data object StartFromSave : ResumeDecision

    data class Resume(
        val file: StateFile,
    ) : ResumeDecision

    /** The autosave cannot be read: say so, keep the file and start from the save RAM. */
    data object AutosaveUnreadable : ResumeDecision

    /** The autosave comes from another built-in core: say so, keep the file and start from the save RAM. */
    data class AutosaveOtherCore(
        val coreName: String,
    ) : ResumeDecision

    /** The save RAM changed since the autosave: let the player pick. */
    data class Choose(
        val file: StateFile,
    ) : ResumeDecision

    /** The save RAM cannot be read: the caller's unreadable-save handling applies, not a silent resume. */
    data object SaveUnreadable : ResumeDecision
}

/** Restart goes back to the autosave whatever the setting and the save RAM; without an autosave it starts normally. */
fun decideRestart(
    autosave: StateRead,
    saveRam: SaveRead,
): ResumeDecision {
    val decision = decideResume(true, autosave, saveRam)
    if (decision is ResumeDecision.Choose) {
        return ResumeDecision.Resume(decision.file)
    }
    return decision
}

/** Compares save RAM hashes, never clocks: the autosave goes with a save RAM it was started from or written with. */
fun decideResume(
    resumeOn: Boolean,
    autosave: StateRead,
    saveRam: SaveRead,
): ResumeDecision {
    if (!resumeOn || autosave is StateRead.Missing) {
        return ResumeDecision.StartFromSave
    }
    if (autosave is StateRead.Unreadable) {
        return ResumeDecision.AutosaveUnreadable
    }
    if (autosave is StateRead.OtherCore) {
        return ResumeDecision.AutosaveOtherCore(autosave.coreName)
    }
    val file = (autosave as StateRead.Loaded).file
    if (saveRam is SaveRead.Unreadable) {
        return ResumeDecision.SaveUnreadable
    }
    if (saveRam is SaveRead.Missing) {
        return ResumeDecision.Resume(file)
    }
    val hash = saveRamHash((saveRam as SaveRead.Loaded).bytes)
    if (hash.contentEquals(file.srmAtWrite) || hash.contentEquals(file.srmAtStart)) {
        return ResumeDecision.Resume(file)
    }
    return ResumeDecision.Choose(file)
}
