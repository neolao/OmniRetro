---
status: in_progress
depends_on: [005]
---
# Rewind

## Description
The user rewinds the last seconds of play after a mistake, like RetroArch's rewind.

## Acceptance Criteria
- [ ] With rewind enabled in the settings, holding a rewind button (touch or gamepad) plays the game backwards, and releasing it resumes from that point
- [ ] The user sets how far back rewind can go, and the memory it uses stays within a limit shown in the settings
- [ ] Rewind is off by default, and with it off the game runs exactly as before

## Notes
LibretroDroid has no built-in rewind: build it from `serializeState()` / `unserializeState()` snapshots in a bounded ring buffer. Snapshot cost per frame matters (real-time loop): consult the rendering/performance expert in framing; heavy cores (N64, PSP, 3DS) may have to exclude it.
