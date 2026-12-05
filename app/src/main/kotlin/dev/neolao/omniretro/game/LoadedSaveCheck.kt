package dev.neolao.omniretro.game

/** Whether the core kept the save [loaded] into its save RAM [core]; a smaller save is a prefix of it. */
internal fun isTaken(
    loaded: ByteArray,
    core: ByteArray,
): Boolean {
    if (loaded.size > core.size) {
        return false
    }
    return loaded.contentEquals(core.copyOf(loaded.size))
}

/** Whether the core save RAM [core] is entirely 0x00 or entirely 0xFF while [loaded] was not entirely that value. */
internal fun isWiped(
    loaded: ByteArray,
    core: ByteArray,
): Boolean {
    if (core.isEmpty()) {
        return false
    }
    return BLANK_VALUES.any { blank -> core.all { it == blank } && !loaded.all { it == blank } }
}

private val BLANK_VALUES = listOf(0x00.toByte(), 0xFF.toByte())
