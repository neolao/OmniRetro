---
status: todo
depends_on: [006, 011, 050, 052, 053]
---
# Disc-Based Games

## Description
CD-based games (PlayStation, Sega CD, PC Engine CD, PSP) come in disc image formats and sometimes span several discs. OmniRetro recognizes and plays them, and lets the user change disc.

## Acceptance Criteria
- [ ] `.cue` + `.bin`, `.chd`, `.pbp` (PlayStation) and `.iso`/`.cso` (PSP) games appear in the library as one game each and start
- [ ] A multi-disc game described by an `.m3u` file appears once in the library, and the in-game menu lets the user switch disc when the game asks for it
- [ ] A `.cue` whose `.bin` files are missing shows which file is missing instead of starting
- [ ] The `.bin` files referenced by a `.cue` are not listed as separate games

## Notes
Disc control goes through the libretro disk interface; check what LibretroDroid exposes. Lemuroid lesson 016: read only the header bytes needed to find a disc's serial. Identification by serial was deferred here from item 006 (the library identifies games by CRC only): add the serial lookup to the game database and the scan.
