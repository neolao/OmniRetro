---
status: todo
depends_on: [047, 048]
---
# PlayStation And Sega CD

## Description
OmniRetro plays PlayStation and Sega CD games with bundled cores, using their BIOS when found, and refuses clearly to start a game whose required BIOS is missing.

## Acceptance Criteria
- [ ] A PlayStation and a Sega CD test game start with sound, saves and save states
- [ ] Settings shows each BIOS of these systems (found, missing or not the right version, required or optional)
- [ ] A game whose required BIOS is missing does not start and shows which file is missing and where to put it

## Notes
Replaces part of item 013. Disc image formats and multi-disc games stay in item 034; this item needs only one single-file disc format to test with.
