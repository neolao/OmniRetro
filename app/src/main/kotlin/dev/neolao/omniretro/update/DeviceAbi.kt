package dev.neolao.omniretro.update

import android.os.Build

/** Which APK of a release runs on a device: the 64-bit one, or the 32-bit one when the device has no 64-bit ABI. */
enum class DeviceAbi { With64Bit, Only32Bit }

fun deviceAbi(): DeviceAbi {
    if (Build.SUPPORTED_64_BIT_ABIS.isEmpty()) {
        return DeviceAbi.Only32Bit
    }
    return DeviceAbi.With64Bit
}
