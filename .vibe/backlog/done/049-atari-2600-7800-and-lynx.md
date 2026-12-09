---
status: done
depends_on: [047]
---
# Atari 2600, 7800 And Lynx

## Description
OmniRetro plays Atari 2600, Atari 7800 and Atari Lynx games with bundled cores; the Lynx BIOS is looked up like the GBA one.

## Acceptance Criteria
- [x] An Atari 2600, a 7800 and a Lynx test ROM each appear under their system in the library and start with sound
- [x] Settings shows the Lynx BIOS line (found, missing or not the right version)
- [x] When the Lynx core cannot run without its BIOS and the BIOS is missing, the game does not start and says which file is missing

## Notes
Replaces part of item 013. Checked on the emulator on 2026-12-09: Handy logs "BIOS file missing" and still starts World Class Soccer without `lynxboot.img`, so the Lynx BIOS is optional and no blocking message is needed (third criterion moot). 2600/7800 runtime checks used local test programs written for the check (colour bars, tone, fire), never added to the project; the 2600 console switches (Diff A/B, Select) could not be observed with them.
