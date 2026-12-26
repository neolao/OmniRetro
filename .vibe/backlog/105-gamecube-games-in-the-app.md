---
status: in_progress
depends_on: [072]
---
# GameCube Games In The App

## Description
OmniRetro plays GameCube games with the Dolphin libretro core on OpenGL ES, like its other consoles. The trial of item 072 runs them smoothly on the Product Owner's Pixel 9a; this item turns it into a real feature.

## Acceptance Criteria
- [ ] GameCube games (`.iso`, `.gcm`, `.gcz`, `.ciso`, `.rvz`) of a ROM folder named like the console show in the library with their title and cover, and start with sound, touch controls and gamepads, up to four players.
- [ ] The progress saved by a game (memory card) is still there after a restart, and goes to the save folder like the saves of the other consoles.
- [ ] Save states work, automatic save on leaving included; if the core cannot do it, the entries are not shown and the reason is recorded in an ADR.
- [ ] PSP `.iso` games keep working as before, and the app says clearly that GameCube is not available where the core cannot run (32-bit devices, no OpenGL ES 3).

## Notes
- Starting point: local branch `trial/gamecube` (commits fa9d010, 17e43c5). It is a trial: each of its choices is looked at again, nothing is merged as is.
- Known from the trial (item 072): saving a state fails, cause not looked for; "GameCube Controller" must be set on each port; the ubershader mode does not compile on OpenGL ES, at least on the emulator; the core reads discs in place.
- Not looked at: games on two discs, titles by the game id read in the disc (like item 087), the GameCube IPL as an optional BIOS, rumble, size added to the APK (about 6 MB for the core and 1.6 MB for Dolphin's data, compressed).
- There is no maintained 32-bit core: not for the Product Owner's Xiaomi TV.
