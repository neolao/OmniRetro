---
status: in_progress
depends_on: [008]
---
# Customize Touch Controls

## Description
The user adjusts the virtual gamepad to their hands, screen and system: each button's size and position, and its transparency. This is a personal, per-device setting, not tied to a game.

## Acceptance Criteria
- [ ] In an edit mode opened from the in-game menu, the user moves and resizes each button separately, with a live preview over the game
- [ ] The user sets the controls' opacity, from almost invisible to fully opaque
- [ ] A layout is saved per system and per orientation, and restored at the next game of that system in that orientation
- [ ] User can reset the current system's layout to the default

## Notes
The layout saved per system and orientation becomes that system's default profile for that orientation once item 030 is done. Stays on the device: never written to the config folder (item 028) nor in a shared game config (item 027). Adding, removing and shortcut buttons are item 029.
