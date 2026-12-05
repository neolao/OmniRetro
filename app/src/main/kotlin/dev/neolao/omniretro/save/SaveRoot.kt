package dev.neolao.omniretro.save

import dev.neolao.omniretro.folder.Folder
import java.io.IOException

/** Where the saves live: app storage, the folder the user chose, or a chosen folder that cannot be reached. */
sealed interface SaveRoot {
    data class AppStorage(
        val folder: Folder,
    ) : SaveRoot

    data class Chosen(
        val folder: Folder,
        val displayName: String,
    ) : SaveRoot

    /** Never replaced by app storage: that would hide the user's saves. */
    data object Unavailable : SaveRoot
}

/**
 * The root for the stored folder [storedUri]: app storage when none was chosen, else the folder
 * opened by [openChosen] from the stored URI, which must throw [IOException] when its root cannot be queried.
 * [permitted] tells whether the app still holds read and write access to the stored folder.
 */
fun resolveSaveRoot(
    storedUri: String?,
    appStorage: Folder,
    permitted: Boolean,
    openChosen: (String) -> SaveRoot.Chosen,
): SaveRoot {
    if (storedUri == null) {
        return SaveRoot.AppStorage(appStorage)
    }
    if (!permitted) {
        return SaveRoot.Unavailable
    }
    try {
        return openChosen(storedUri)
    } catch (e: IOException) {
        return SaveRoot.Unavailable
    }
}

enum class FolderChoice { Chosen, Refused }

/**
 * Adopts [newUri], whose [root] was just opened, only when it passes [probeFolder]: it is then
 * handed to [store] and the grant of [currentUri] is released. A refused folder keeps the setting
 * and its fresh grant is released, unless it is the current folder.
 */
fun chooseFolder(
    root: Folder,
    newUri: String,
    currentUri: String?,
    store: (String) -> Unit,
    release: (String) -> Unit,
): FolderChoice {
    if (!probeFolder(root)) {
        if (newUri != currentUri) {
            release(newUri)
        }
        return FolderChoice.Refused
    }
    store(newUri)
    if (currentUri != null && currentUri != newUri) {
        release(currentUri)
    }
    return FolderChoice.Chosen
}
