---
status: done
depends_on: [047]
---
# Arcade Games With FBNeo

## Description
OmniRetro plays arcade games (FinalBurn Neo romsets) with a bundled core, including Neo Geo games that need the Neo Geo BIOS.

## Acceptance Criteria
- [x] An arcade test romset appears in the library under Arcade with its game name and starts with sound
- [x] Settings shows the Neo Geo BIOS line; a Neo Geo game whose BIOS is missing does not start and says which file is missing
- [x] Without a gamepad, the touch controls show the arcade buttons and a coin (Select) button

## Notes
Replaces part of item 013. Arcade games are zip romsets: a zip is the game itself, not an archive holding one ROM, unlike the other systems.

## Done
2026-12-14. Checked on the emulator with Gridlee (free from mamedev.org, not committed): listed under Arcade by its name outside an arcade folder, starts with sound, only button 1 + Coin + Start shown, quick save/load, fast forward; a fake clone (sf2ceua.zip) and a fake Neo Geo game (mslug.zip) are refused naming sf2ce.zip and neogeo.zip; an incomplete Gridlee is refused; Settings shows neogeo.zip "Missing — required to play". Left to the PO's device: a vertical game upright, a Neo Geo game with a real neogeo.zip, a 4- or 6-button game, rewind playback. APK 32.7 MB → 74.6 MB.
