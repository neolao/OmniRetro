package dev.neolao.omniretro.save

import dev.neolao.omniretro.folder.Folder
import java.io.IOException

/** The outcome of opening the folder where a game's save lives and reading the save from it. */
sealed interface SaveOpening {
    /** [saves] is the folder of the system; [chosen] tells whether it is in the folder the user chose. */
    class Ready(
        val saves: Folder,
        val chosen: Boolean,
        val read: SaveRead,
    ) : SaveOpening

    /** The chosen folder cannot be reached or used; [cause] is null when it is not even available. */
    class Unreachable(
        val cause: IOException?,
    ) : SaveOpening

    /** App storage cannot be used. */
    class Failed(
        val cause: IOException,
    ) : SaveOpening
}

/** Opens the `<system>` folder of [root] and reads [saveName] there. Blocking, under the save lock. */
fun openSaveFolder(
    root: SaveRoot,
    system: String,
    saveName: String,
): SaveOpening {
    when (root) {
        is SaveRoot.Unavailable -> return SaveOpening.Unreachable(null)
        is SaveRoot.AppStorage -> return openSystemFolder(root.folder, system, saveName, chosen = false)
        is SaveRoot.Chosen -> return openSystemFolder(root.folder, system, saveName, chosen = true)
    }
}

private fun openSystemFolder(
    root: Folder,
    system: String,
    saveName: String,
    chosen: Boolean,
): SaveOpening {
    try {
        val saves = root.subfolder(system, create = true)
        if (saves == null) {
            return unusable(IOException("Cannot create the folder of $system"), chosen)
        }
        return SaveOpening.Ready(saves, chosen, readSave(saves, saveName))
    } catch (e: IOException) {
        return unusable(e, chosen)
    }
}

/** A chosen folder that cannot be used is never replaced by app storage: that would hide the user's saves. */
private fun unusable(
    cause: IOException,
    chosen: Boolean,
): SaveOpening {
    if (chosen) {
        return SaveOpening.Unreachable(cause)
    }
    return SaveOpening.Failed(cause)
}

/** The outcome of opening the folder of a system to list its save states. */
sealed interface StatesOpening {
    class Ready(
        val folder: Folder,
    ) : StatesOpening

    /** The system has no folder yet: no state was ever written. */
    data object NoStates : StatesOpening

    /** The folder cannot be reached; [cause] is null when the root is not even available. */
    class Unreachable(
        val cause: IOException?,
    ) : StatesOpening
}

/** Opens the `<system>` folder of [root] for its states without creating it. Blocking, under the save lock. */
fun openStatesFolder(
    root: SaveRoot,
    system: String,
): StatesOpening {
    when (root) {
        is SaveRoot.Unavailable -> return StatesOpening.Unreachable(null)
        is SaveRoot.AppStorage -> return existingSystemFolder(root.folder, system)
        is SaveRoot.Chosen -> return existingSystemFolder(root.folder, system)
    }
}

private fun existingSystemFolder(
    root: Folder,
    system: String,
): StatesOpening {
    try {
        val folder = root.subfolder(system, create = false)
        if (folder == null) {
            return StatesOpening.NoStates
        }
        return StatesOpening.Ready(folder)
    } catch (e: IOException) {
        return StatesOpening.Unreachable(e)
    }
}
