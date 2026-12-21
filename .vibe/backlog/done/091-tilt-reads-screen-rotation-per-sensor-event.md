---
status: done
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

## Outcome (2026-12-21)
The screen turn is held by the game screen, read when it resumes and refreshed by a display listener (portrait, landscape and the other landscape checked on the emulator: 0 -> 90 -> 270 -> 0). Criterion 3 is not met as worded: BACK to pause took 33.2 s before and 31.6 s after on the emulator, and a thread dump during the delay showed the game's main thread idle; the delay comes from the emulator (its `input` command alone takes about 15 s), not from the rotation query. No player-visible change was shown, so no CHANGELOG entry.
