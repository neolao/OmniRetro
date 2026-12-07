---
status: todo
depends_on: [047]
---
# Arcade Games With FBNeo

## Description
OmniRetro plays arcade games (FinalBurn Neo romsets) with a bundled core, including Neo Geo games that need the Neo Geo BIOS.

## Acceptance Criteria
- [ ] An arcade test romset appears in the library under Arcade with its game name and starts with sound
- [ ] Settings shows the Neo Geo BIOS line; a Neo Geo game whose BIOS is missing does not start and says which file is missing
- [ ] Without a gamepad, the touch controls show the arcade buttons and a coin (Select) button

## Notes
Replaces part of item 013. Arcade games are zip romsets: a zip is the game itself, not an archive holding one ROM, unlike the other systems.
