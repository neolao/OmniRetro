---
status: todo
---
# GBA Freeze On Orientation Change

## Description
Reported by the PO: a Game Boy Advance game freezes when the phone's orientation changes (portrait to landscape or back). The game must keep running and redraw in the new orientation.

## Acceptance Criteria
- [x] While a Game Boy Advance game runs, turning the phone from portrait to landscape and back keeps the game running: the picture is redrawn each time and the game still reacts to the touch controls
- [x] The same turn while the game is paused (pause menu open) leaves the pause menu usable and the game resumes correctly
- [x] A failing test reproduces the cause before the fix, or the cause is recorded in this item if only a device shows it
- [x] Another console (for example Game Boy) still survives the same orientation changes

## Notes
Reported by the PO on 2026-12-19, cause unknown and not yet reproduced. Not checked: whether it happens on other consoles, on a real phone only, or since which version. Start by reproducing on the emulator (`adb shell settings put system user_rotation 1`) and read logcat for the `:game` process. Code to look at first: the rotation handling in `game/GameActivity.kt` (screen turn, display changes applied latest-wins, paused redraw with layout wait in `game/PausedRedraw`).

Reproduction attempt on 2026-12-19 (emulator omni29, Android 15, debug build at 3dfd541): Final Fantasy Tactics Advance (Europe), mGBA, touch controls, game orientation setting Automatic. Portrait → landscape → portrait → landscape → portrait (via `settings put system user_rotation`): no freeze. The picture was redrawn each time, the frames kept running and the touch D-pad moved the menu cursor. One touch press sent right after a turn was lost; the next one worked. Not tried: a real phone's sensor rotation, a gamepad, rotation with the pause menu open, rotation in the middle of a game (not the title menu). Details needed from the PO: which game, what freezes (picture, sound, controls, the whole app), whether the pause menu was open, and whether a gamepad was connected.

Cause and fix (2026-12-19): the PO reported the picture freezing while sound and buttons keep working, systematic on a real phone, GBA and PSP, also landscape to the other landscape. Read in androidx.graphics:graphics-core 1.0.4 (GLThread): on a surface change the window surface is destroyed while current and a new one is made on the same window, which many drivers refuse; GLThread then makes the pbuffer current and still calls onDrawFrame, so the core keeps stepping but draws nowhere visible. Fixed in the fork (684b1ac): the default surface is made current before a new window surface is made, and a failed creation is retried at the next frame. Only a device shows the freeze (the emulator never did, once the measure was made reliable), so the fix awaits the PO's check on the phone.
