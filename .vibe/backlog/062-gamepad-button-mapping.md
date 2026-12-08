---
status: todo
---
# Gamepad Button Mapping

## Description
Let the player choose which physical gamepad button triggers each console button, because pads label and place their buttons differently and a handheld's layout may not match the console's. Today the mapping is fixed.

## Acceptance Criteria
- [ ] In Settings, the player can pick a console button and press a physical gamepad button to assign it; the new assignment shows right away
- [ ] In game, the remapped buttons drive the console as assigned, and the default mapping is unchanged until the player edits it
- [ ] A physical button cannot silently serve two console buttons: assigning one already in use asks to swap or cancel
- [ ] The player can reset the mapping to the default, and the mapping is kept after the app restarts
- [ ] The mapping screen itself can be used with a gamepad (D-pad, A, B), as the rest of the app

## Notes
Open questions: one mapping for all consoles or one per console; one per connected pad model (by device name) or global; whether the shortcut buttons (pause, fast forward, rewind) are remapped from the same screen. Test with `adb shell input gamepad keyevent` (gamepad source), see ADR 022 and game/GameActivity.kt key handling.
