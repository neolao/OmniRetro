---
status: done
depends_on: [052, 053]
---
# Sega CD And PSP Saves In Save Folder

## Description
The Sega CD and PSP emulators write the games' in-game saves themselves into the app's internal storage instead of the save folder: the Sega CD backup RAM goes to one file per region shared by every game, the PSP saves to the emulator's own memory stick folder. These saves are not synced by Syncthing, not backed up, not covered by the save rules, and are lost when the app is uninstalled. Keep each Sega CD and PSP game's in-game save in the save folder, like the other consoles' saves.

## Acceptance Criteria
- [x] After saving in a Sega CD or PSP game and leaving it, the game's save is in the save folder under that console's subfolder, one save per game
- [x] A Sega CD or PSP game started on a device whose save folder holds that game's save (for example synced by Syncthing) finds its progress
- [x] A save changed on another device while the game runs is not overwritten, as for the other consoles
- [x] Saves the emulators already wrote inside the app before this change are not lost

## Notes
Raised by the PO during item 052 (2026-12-15), widened to PSP during item 053 (2026-12-16). Genesis Plus GX writes `scd_U.brm`, `scd_E.brm` and `scd_J.brm` (per region) into the save directory the frontend gives it (`filesDir/core-saves`); the Sega CD backup RAM is not exposed as the libretro save RAM (not verified beyond the libretro.c read during 052). The core option `genesis_plus_gx_system_bram` switches to one file per game (`<game>.brm`); the backup cartridge RAM has its own option (`genesis_plus_gx_cart_bram`). PPSSPP sets its memory stick to the frontend save directory: its log during 053 showed `files/core-saves/PSP/...`; a PSP save is a folder per game under `PSP/SAVEDATA` (PPSSPP convention, not verified on the device).

PO decisions (2026-12-22): patch and rebuild the Genesis Plus GX core so its backup RAM is the libretro save RAM; Sega CD save named `<game>.brm`; PSP saves kept as PSP folders (`psp/PSP/SAVEDATA/<code>/`), readable by PPSSPP and RetroArch; same rules as the other consoles. The Sega CD backup cartridge is not covered.

Done on 2026-12-22 (ADR 046). Checked on emulators (64-bit, arm64 code, 32-bit) with a test disc and a test BIOS made for it, and a PSP test program; no real Sega CD or PSP game was played. Before this change the Sega CD saves were lost on leaving a game (seen on the previous build). `site/texts` still says these saves stay in the app: to update with the next release.
