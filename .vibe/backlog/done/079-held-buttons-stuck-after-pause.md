---
status: done
---
# Held Buttons Stuck After Pause

## Description
When the game pauses while a gamepad button is held, OmniRetro releases the held buttons, but it releases them as they were before the A/B and X/Y swap and always on the first player's port. A player who holds A when the pause opens finds the console's B button still pressed after resuming, and the buttons and sticks held on a second gamepad stay pressed on that player's port. An analog trigger pulled on a second gamepad also presses L2/R2 for the first player.

## Acceptance Criteria
- [x] Holding any gamepad button while the pause opens, then resuming, leaves no console button pressed
- [x] Buttons and sticks held on a second gamepad are released on that gamepad's own port when the pause opens
- [x] An analog trigger pulled on a second gamepad presses L2/R2 for the second player, not the first

## Notes
Found in the internal review of item 078 (2026-12-13); the behaviour predates 078 (LibretroDroid 0.14.0 released held keys the same way). `HeldKeys` stores the raw Android key code before `retroKeyOf` swaps it and picks the port; `releaseGamepad` and `triggerKey` in `GameActivity` send raw codes on port 0. Record the `RetroKey` actually sent and release that. Real gamepads are needed to check it on a device (adb gamepad keys have no controller number).

## Done
Fixed on 2026-12-13: `HeldKeys` translates (`retroKeyOf`, `stickMovesOf`) and records every gamepad key, analog trigger and stick move as sent, and releases them on their port; criteria covered by `HeldKeysTest`. A trigger from a device with controller number 0 no longer reaches the core, like keys (PO-approved in the plan). Checked on the emulator (pause while holding A, resume: game runs with sound, no crash); the real-gamepad check (held button, second pad, L2 on pad 2) is the PO's on a device.
