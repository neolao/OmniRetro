package dev.neolao.omniretro.home

import dev.neolao.omniretro.update.DeviceAbi

val SLOW_ON_32_BIT = setOf("n64", "psp", "nds")

/** Whether to warn before a [system] game starts in the built-in emulator; [silenced] once the player ticked "Don't ask again". */
fun warnsAboutSpeed(
    system: String,
    abi: DeviceAbi,
    silenced: Boolean,
): Boolean = abi == DeviceAbi.Only32Bit && system in SLOW_ON_32_BIT && !silenced
