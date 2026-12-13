---
status: todo
---
# Remove Unused Trigger Axis Filter

## Description
On the game screen, every gamepad motion with an analog trigger pulled is copied with the trigger axes zeroed before the sticks are sent to the core. The stick path only reads the hat and stick axes, so this copy no longer changes what the core receives, yet it allocates a new event each time and never frees it, and its comment and the game module doc claim it keeps triggers from reaching the core twice.

## Acceptance Criteria
- [ ] The trigger axis filter and its now-unused import are removed from the game screen
- [ ] Sticks still move the game and analog trigger pulls still act as their mapped buttons, checked on the emulator
- [ ] A test shows the stick moves sent to the core ignore the trigger axes
- [ ] The game module doc no longer says trigger axes are zeroed in what the core sees

## Notes
Found in the internal review of item 079 (2026-12-13); predates 079 (introduced with the gamepad mapping, commit 83e8c70). Code: `withoutTriggerAxes` and `TRIGGER_AXES` in `GameActivity`, `stickMovesOf` in `game/RetroInput.kt` (reads HAT_X/Y, X/Y, Z/RZ only), `TRIGGER_AXES` in `gamepad/PadKeys.kt`.
