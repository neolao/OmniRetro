---
status: in_progress
depends_on: [004]
---
# Save States And Autosave

## Description
The user can save and load the exact game state at any moment, and the game resumes where it was left. States live in the chosen save folder so they sync like saves.

## Acceptance Criteria
- [ ] User can save to and load from numbered slots, each showing a screenshot and its date
- [ ] States and their screenshots are written in the chosen save folder, in the game's system subfolder, named after the ROM file, so they sync with the saves
- [ ] Closing a game writes an autosave state, and reopening it resumes from that state
- [ ] Quick save and quick load show a confirmation only when the action succeeded, and an error otherwise
- [ ] An empty or truncated state file is reported as unreadable, not as a crash or a silently empty slot

## Notes
Lessons from Lemuroid items 002, 012 and 014 (slot count defined once). State and its metadata must be written so a crash between them leaves a consistent slot.
