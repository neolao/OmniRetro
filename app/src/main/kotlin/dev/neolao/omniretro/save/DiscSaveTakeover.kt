package dev.neolao.omniretro.save

import dev.neolao.omniretro.folder.Folder

sealed interface DiscSaveTakeover {
    /** The save of disc 1 was copied as the save of the set. */
    data object Copied : DiscSaveTakeover

    /** The set has a save (readable or not: the save flow reports an unreadable one), or disc 1 has none, or both are named alike: nothing to copy. */
    data object NotNeeded : DiscSaveTakeover

    class Failed(
        val cause: Exception,
    ) : DiscSaveTakeover
}

/**
 * Gives the disc set [setName] the save of its disc 1 [discName] when it has no save of its own (ADR 036); the old save is
 * kept and a save of the set is never replaced. Blocking, under the save lock, before the game reads its save.
 */
fun takeOverDiscSave(
    saves: Folder,
    setName: String,
    discName: String,
): DiscSaveTakeover {
    if (setName == discName) {
        return DiscSaveTakeover.NotNeeded
    }
    val target = saveFileName(setName)
    if (readSave(saves, target) !is SaveRead.Missing) {
        return DiscSaveTakeover.NotNeeded
    }
    val old = readSave(saves, saveFileName(discName))
    if (old is SaveRead.Unreadable) {
        return DiscSaveTakeover.Failed(old.cause)
    }
    if (old !is SaveRead.Loaded) {
        return DiscSaveTakeover.NotNeeded
    }
    val write = writeSave(saves, target, old.bytes)
    if (write is SaveWrite.Failed) {
        return DiscSaveTakeover.Failed(write.cause)
    }
    return DiscSaveTakeover.Copied
}
