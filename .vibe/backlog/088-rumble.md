---
status: todo
depends_on: [008, 010]
---
# Rumble

## Description
The player feels rumble when the game supports it: the phone or the gamepad vibrates when the console's emulator asks for it. Split from item 012 (Tilt Input And Rumble).

## Acceptance Criteria
- [ ] Games whose core reports rumble vibrate the phone, or the gamepad that plays when it has a vibrator
- [ ] The user can turn rumble off, and no game then vibrates
- [ ] Rumble is not collected for a core that does not support it, nor while rumble is turned off

## Notes
Lesson from Lemuroid item 014 (rumble collected even when disabled).
