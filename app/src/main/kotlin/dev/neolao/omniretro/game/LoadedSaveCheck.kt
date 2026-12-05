package dev.neolao.omniretro.game

/** Whether the core kept the save [loaded] into its save RAM [core]; a smaller save is a prefix of it. */
internal fun coreKeptSave(
    loaded: ByteArray,
    core: ByteArray,
): Boolean {
    if (loaded.size > core.size) {
        return false
    }
    return loaded.contentEquals(core.copyOf(loaded.size))
}

/**
 * A [loaded] save that is itself blank (entirely 0x00 or 0xFF) is never erased. Whether the game erased the save [loaded] from its save RAM [core]: [core] is entirely 0x00 or entirely 0xFF
 * while [loaded] was not, or more than half of the [loaded] bytes were rewritten (a missing byte counts as rewritten).
 */
internal fun gameErased(
    loaded: ByteArray,
    core: ByteArray,
): Boolean {
    if (core.isEmpty()) {
        return false
    }
    if (BLANK_VALUES.any { blank -> loaded.all { it == blank } }) {
        return false
    }
    if (BLANK_VALUES.any { blank -> core.all { it == blank } && !loaded.all { it == blank } }) {
        return true
    }
    val changed = loaded.indices.count { index -> index >= core.size || loaded[index] != core[index] }
    return changed * 2 > loaded.size
}

private val BLANK_VALUES = listOf(0x00.toByte(), 0xFF.toByte())
