---
status: in_progress
depends_on: [005]
---
# Recover From A Core Crash

## Description
An emulator core can crash on some games. When it does, OmniRetro must not take the user's progress or the app down with it.

## Acceptance Criteria
- [ ] When the core crashes during a game, the user sees an error screen naming the game, and the app itself stays usable
- [ ] The error screen offers to restart the game from its last autosave, or to go back to the library
- [ ] A save state or save file being written when the crash happens does not replace the previous good one

## Notes
Lemuroid runs the game in a separate process (`:game`) and has a dedicated crash screen (`gamecrash`); consider the same isolation, since a native crash kills the whole process.
