---
status: in_progress
depends_on: [047]
---
# Atari 2600, 7800 And Lynx

## Description
OmniRetro plays Atari 2600, Atari 7800 and Atari Lynx games with bundled cores; the Lynx BIOS is looked up like the GBA one.

## Acceptance Criteria
- [ ] An Atari 2600, a 7800 and a Lynx test ROM each appear under their system in the library and start with sound
- [ ] Settings shows the Lynx BIOS line (found, missing or not the right version)
- [ ] When the Lynx core cannot run without its BIOS and the BIOS is missing, the game does not start and says which file is missing

## Notes
Replaces part of item 013. Whether the Lynx core needs its BIOS or only prefers it is to check (not verified).
