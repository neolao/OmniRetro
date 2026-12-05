---
status: done
depends_on: [003, 004]
---
# Save Write Timing Setting

## Description
The user chooses in the settings when OmniRetro writes the in-game save: when leaving the game screen (default, set by item 003), only when the game is closed, or also periodically while playing.

## Acceptance Criteria
- [x] The settings screen offers three choices: "when leaving the screen" (default), "when closing the game only", "also every N minutes"
- [x] With the periodic choice, the user picks the interval among 1, 5 and 10 minutes, and a changed save is written at that interval while playing
- [x] A save that has not changed since the last write is never rewritten, whatever the choice
- [x] The choice survives an app restart

## Notes
Decided while framing item 003 (2026-11-29). The settings screen is created by item 004.
