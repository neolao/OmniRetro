---
status: todo
depends_on: [022]
---
# NES, SNES And Game Boy Color

## Description
OmniRetro plays NES, SNES, Game Boy and Game Boy Color games with bundled cores, like it plays Game Boy Advance games today. It is the first family beyond the GBA, so it also sets up what every later system reuses: one bundled core per system, each system with its own touch controls, display settings and BIOS line.

## Acceptance Criteria
- [ ] A NES, a SNES, a Game Boy and a Game Boy Color test ROM each appear under their system in the library and start with sound, saves and save states
- [ ] Without a gamepad, each system shows touch controls with exactly the buttons its gamepad has (no L/R on NES or Game Boy)
- [ ] Display settings and core options exist per system in Settings, as for the GBA

## Notes
Replaces part of item 013 (split per system family, PO decision 2026-12-07). Cores are bundled, never downloaded.
