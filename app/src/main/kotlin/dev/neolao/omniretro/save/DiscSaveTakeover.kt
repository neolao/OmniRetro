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
 * Copies the save of disc 1, [discSave], as the save of its set, [setSave], when the set has none (ADR 036); the old save is
 * kept and a save of the set is never replaced. Blocking, under the save lock, before the game reads its save.
 */
fun takeOverDiscSave(
    saves: Folder,
    setSave: String,
    discSave: String,
): DiscSaveTakeover {
    if (setSave == discSave) {
        return DiscSaveTakeover.NotNeeded
    }
    if (readSave(saves, setSave) !is SaveRead.Missing) {
        return DiscSaveTakeover.NotNeeded
    }
    val old = readSave(saves, discSave)
    if (old is SaveRead.Unreadable) {
        return DiscSaveTakeover.Failed(old.cause)
    }
    if (old !is SaveRead.Loaded) {
        return DiscSaveTakeover.NotNeeded
    }
    val write = writeSave(saves, setSave, old.bytes)
    if (write is SaveWrite.Failed) {
        return DiscSaveTakeover.Failed(write.cause)
    }
    return DiscSaveTakeover.Copied
}
