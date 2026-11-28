---
status: todo
depends_on: [014, 030]
---
# Gamepad Overlay Over External Emulators

## Description
When a game runs in an external emulator, OmniRetro draws its own touch gamepad on top of it, so the user gets the same controls whatever the emulator.

## Acceptance Criteria
- [ ] With the overlay enabled, launching a game in an external emulator shows OmniRetro's touch controls on top of the emulator
- [ ] Presses on the overlay reach the emulator as gamepad inputs
- [ ] The overlay disappears when the user leaves the emulator, and does not show over other apps
- [ ] When the permission the overlay needs is not granted, the user is guided to grant it and the game still launches without the overlay

## Notes
Open question to settle in framing: how inputs reach the other app. A plain overlay window (`SYSTEM_ALERT_WINDOW`) can draw but not inject key events; candidates are an accessibility service, a virtual input device via Shizuku/ADB, or emulators that accept external input. A spike is likely needed first. Shows the touch control profile assigned to the game's system for the current orientation (items 009 and 030), and follows the phone's rotation like the game screen.
