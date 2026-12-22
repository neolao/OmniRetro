package dev.neolao.omniretro.touch

/** What the gamepad rule needs to know about an input device. */
data class InputDeviceInfo(
    val sources: Int,
    val isVirtual: Boolean,
)

// InputDevice.SOURCE_GAMEPAD and InputDevice.SOURCE_JOYSTICK, kept as numbers so the rule runs without Android.
private const val SOURCE_GAMEPAD = 0x00000401
private const val SOURCE_JOYSTICK = 0x01000010

/** True when an input [sources] mask says a gamepad or a joystick. */
fun isGamepad(sources: Int): Boolean =
    sources and SOURCE_GAMEPAD == SOURCE_GAMEPAD || sources and SOURCE_JOYSTICK == SOURCE_JOYSTICK

/** True when a physical gamepad or joystick is among [devices]; virtual devices do not count. */
fun hasGamepad(devices: List<InputDeviceInfo>): Boolean = devices.any { !it.isVirtual && isGamepad(it.sources) }

/** True when the touch controls are in use: no gamepad is present and the device is not a television, which has no touch. */
fun touchInUse(
    gamepadPresent: Boolean,
    television: Boolean,
): Boolean = !gamepadPresent && !television
