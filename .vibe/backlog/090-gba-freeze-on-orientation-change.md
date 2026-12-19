---
status: todo
---
# GBA Freeze On Orientation Change

## Description
Reported by the PO: a Game Boy Advance game freezes when the phone's orientation changes (portrait to landscape or back). The game must keep running and redraw in the new orientation.

## Acceptance Criteria
- [ ] While a Game Boy Advance game runs, turning the phone from portrait to landscape and back keeps the game running: the picture is redrawn each time and the game still reacts to the touch controls
- [ ] The same turn while the game is paused (pause menu open) leaves the pause menu usable and the game resumes correctly
- [ ] A failing test reproduces the cause before the fix, or the cause is recorded in this item if only a device shows it
- [ ] Another console (for example Game Boy) still survives the same orientation changes

## Notes
Reported by the PO on 2026-12-19, cause unknown and not yet reproduced. Not checked: whether it happens on other consoles, on a real phone only, or since which version. Start by reproducing on the emulator (`adb shell settings put system user_rotation 1`) and read logcat for the `:game` process. Code to look at first: the rotation handling in `game/GameActivity.kt` (screen turn, display changes applied latest-wins, paused redraw with layout wait in `game/PausedRedraw`).
