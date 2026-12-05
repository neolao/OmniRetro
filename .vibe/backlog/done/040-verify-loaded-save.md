---
status: done
depends_on: [003, 004]
---
# Verify The Loaded Save Was Taken

## Description
A `.srm` that is found and read can still be ignored by the emulator or rejected by the game, and the player sees no message: the game starts as if there were no save. The app checks that the save was really taken and protects the original file when it was not.

## Acceptance Criteria
- [x] Right after the game starts, the app compares the core's save memory with the loaded file; when they differ, it tells the player the save was not taken by the emulator
- [x] The message names the file size and the most the emulator accepts (narrowed: LibretroDroid does not expose the detected chip; a smaller file that is taken raises no alert, PO decision)
- [x] When the save memory is wiped (all zeros or all `FF`) or more than half rewritten in the first 10 s of play, the app says the game seems to have erased or rewritten the save
- [x] In each of these cases the original `.srm` is never overwritten (PO decision: no overwrite path at all); the player quits or plays on with the progress set aside

## Notes
Reported by the PO with a real `.srm` that gave no progress in game; the PO will provide the files (ROM name, save name and size, source emulator) to reproduce it. mGBA logs the detected chip to logcat (`GBA Memory: Detected EEPROM savegame`); whether LibretroDroid exposes the chip type or the core's save memory size to the app is not verified yet, check it first. A save of the right size that the game ignores without wiping (another region's save) cannot be seen from outside.
