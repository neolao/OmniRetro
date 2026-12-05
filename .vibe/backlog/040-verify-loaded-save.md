---
status: in_progress
depends_on: [003, 004]
---
# Verify The Loaded Save Was Taken

## Description
A `.srm` that is found and read can still be ignored by the emulator or rejected by the game, and the player sees no message: the game starts as if there were no save. The app checks that the save was really taken and protects the original file when it was not.

## Acceptance Criteria
- [ ] Right after the game starts, the app compares the core's save memory with the loaded file; when they differ, it tells the player the save was not taken by the emulator
- [ ] When the file size does not match the save chip the core detected (EEPROM, SRAM, Flash), the app says the save has an unexpected format, naming both sizes
- [ ] When the save memory is wiped (all zeros or all `FF`) in the first seconds without the player saving, the app says the game seems to have refused the save
- [ ] In each of these cases the original `.srm` is never overwritten by the game's memory unless the player confirms

## Notes
Reported by the PO with a real `.srm` that gave no progress in game; the PO will provide the files (ROM name, save name and size, source emulator) to reproduce it. mGBA logs the detected chip to logcat (`GBA Memory: Detected EEPROM savegame`); whether LibretroDroid exposes the chip type or the core's save memory size to the app is not verified yet, check it first. A save of the right size that the game ignores without wiping (another region's save) cannot be seen from outside.
