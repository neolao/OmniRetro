---
status: todo
---
# Gamepad Tab Keys At Launch

## Description
Right after the app opens, nothing is selected, so the first press on L or R is ignored until the D-pad has been pressed once (seen in item 056 with an emulator-simulated gamepad). A gamepad player should be able to switch tabs straight away.

## Acceptance Criteria
- [ ] Right after launch, with a gamepad and no prior key press, L and R switch the home screen tabs on the first press
- [ ] After that first press the selection ring shows in the new tab's content, as it does today after a D-pad press
- [ ] Touch use is unchanged: no selection ring appears when the app is used by touch only

## Notes
Check with `adb shell input gamepad keyevent` (gamepad source). Related: ADR 022, home/LibraryScreen.kt key handling.
