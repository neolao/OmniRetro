---
status: todo
depends_on: [056]
---
# Feedback While Loading And Busy

## Description
Several screens stay silent while something runs or fails, found by the UX audit of 2026-12-08 (`.ux/audit/2026-12-08.md` F16, F17, F18, F29, F30). The player should always see that the app is working, or why something is missing.

## Acceptance Criteria
- [ ] During the first library scan, the Systems and Search tabs show the scan progress instead of "no system" or "no match"
- [ ] When the config folder cannot be reached, a console's screen shows the core options title with the "config folder unreachable" message instead of hiding the section
- [ ] While a previous save is being restored, the screen shows a busy state and further taps on the list are ignored; pause entries, Rescan and config import/export show a visible busy state while they run
- [ ] When copying the saves to a new folder fails, the dialog offers Retry

## Notes
Uses the visual style chosen in 056.
