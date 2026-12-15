---
status: todo
depends_on: [052]
---
# Sega CD Saves In Save Folder

## Description
The Sega CD emulator writes the games' in-game saves (backup RAM) itself into the app's internal storage, one file per region shared by every game, instead of the save folder. These saves are not synced by Syncthing, not backed up, not covered by the save rules, and are lost when the app is uninstalled. Keep each Sega CD game's in-game save in the save folder, like the other consoles' saves.

## Acceptance Criteria
- [ ] After saving in a Sega CD game and leaving it, the game's save file is in the save folder under the Sega CD subfolder, one file per game
- [ ] A Sega CD game started on a device whose save folder holds that game's save (for example synced by Syncthing) finds its progress
- [ ] A save changed on another device while the game runs is not overwritten, as for the other consoles
- [ ] Saves the emulator already wrote inside the app before this change are not lost

## Notes
Raised by the PO during item 052 (2026-12-15). Genesis Plus GX writes `scd_U.brm`, `scd_E.brm` and `scd_J.brm` (per region) into the save directory the frontend gives it (`filesDir/core-saves`); the Sega CD backup RAM is not exposed as the libretro save RAM (non vérifié beyond the libretro.c read during 052). The core option `genesis_plus_gx_system_bram` switches to one file per game (`<game>.brm`); the backup cartridge RAM has its own option (`genesis_plus_gx_cart_bram`).
