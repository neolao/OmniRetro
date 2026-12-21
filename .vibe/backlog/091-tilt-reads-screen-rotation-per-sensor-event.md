---
status: todo
---
# Tilt Reads Screen Rotation Per Sensor Event

## Description
With tilt control on, every sensor event calls `GameActivity.screenTurn` (GameActivity.kt:1138), which asks the system for `windowManager.defaultDisplay.rotation` (GameActivity.kt:1139) on the main thread. The sensor is registered at `SENSOR_DELAY_GAME` (TiltSensor.kt:37), so this system call runs many times a second and may delay keys and the pause.

## Acceptance Criteria
- [ ] A tilt sensor event does not query the display rotation from the system.
- [ ] After the phone is rotated during a game, tilt still moves the D-pad or stick in the direction matching the new screen orientation.
- [ ] On the emulator, with tilt on for a game, keys and opening the pause respond without the delay seen before.

## Notes
Observed on the emulator (AVD omni29, Android 10) during item 055: a thread dump (`adb shell debuggerd -j`) caught the main thread in that call while keys and the pause opened with tens of seconds of delay on a Game Boy game with tilt on. The link between the two is a hypothesis, not measured.
Fix direction: read the rotation once and update it on configuration change (the activity already re-applies tilt at GameActivity.kt:1158), so a sensor event no longer calls the system. Listener: `onSensorChanged` at TiltSensor.kt:67; tilt applied in `applyTilt` (GameActivity.kt:1116, sensor created at GameActivity.kt:1131).
