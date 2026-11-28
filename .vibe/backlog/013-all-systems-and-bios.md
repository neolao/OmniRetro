---
status: todo
depends_on: [006, 022]
---
# Support All Lemuroid Systems And BIOS

## Description
OmniRetro runs the same systems as Lemuroid with bundled cores, using the BIOS files found by item 022.

## Acceptance Criteria
- [ ] Each Lemuroid system (Atari 2600/7800/Lynx, NES, SNES, GB/GBC/GBA, Genesis/Sega CD/SMS/Game Gear, N64, PSX, PSP, FBNeo arcade, NDS, PC Engine, NGP/NGPC, WonderSwan/Color, 3DS) launches a test ROM with its core
- [ ] A game whose required BIOS is missing shows which file is missing instead of starting
- [ ] Core asset archives (for example PPSSPP) are extracted safely: an entry whose path leaves the target folder is rejected

## Notes
Lesson from Lemuroid item 004 (zip slip). Cores are bundled, never downloaded, so Lemuroid item 009 does not apply. Can be split per system family if too large.
