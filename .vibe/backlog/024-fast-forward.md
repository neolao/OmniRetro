---
status: in_progress
depends_on: [011]
---
# Fast Forward

## Description
The user speeds the game up to skip slow passages, like RetroArch's fast forward.

## Acceptance Criteria
- [ ] From the in-game menu or a configurable gamepad shortcut, the user toggles fast forward and the game runs at the chosen speed (×2 to ×4)
- [ ] The speed is set in the settings and an on-screen indicator shows when fast forward is on
- [ ] Turning fast forward off returns the game to normal speed with sound back in sync

## Notes
LibretroDroid exposes `setFrameSpeed(int)`.
