---
status: blocked
---
# Nintendo 3DS

## Description
OmniRetro plays Nintendo 3DS games with a bundled core, if one runs well enough on real phones. Moved out of item 054 (2026-12-08): the only libretro core, Citra, is arm64 only, about 32 MB, has no save states in Lemuroid, and may need hardware rendering that LibretroDroid 0.14.0 is not known to support.

## Acceptance Criteria
- [ ] A feasibility test on a real arm64 device shows whether a 3DS test game starts and runs at a playable speed inside OmniRetro; the result decides whether the rest of this item goes ahead
- [ ] If it goes ahead: a `.3ds` game starts with sound and saves, and the app tells the player clearly on a device or emulator where the 3DS core cannot run
- [ ] Settings shows any system files the 3DS core needs, and a game whose required file is missing does not start and says which file is missing

## Notes
Starts with a spike. Open questions: Citra libretro core availability and version for Android, hardware render support in LibretroDroid, save state support, app size (+32 MB), the circle pad (item 032) and the touch screen (item 033). The x86_64 emulator used for runtime checks has no Citra build, so KnownSystemsTest's two-ABI rule needs an exception.

## Blocked
2026-12-23: the first criterion is a feasibility test on a real arm64 phone with a 3DS test game, which the Product Owner has to run: the emulators of this machine are x86_64 or run arm64 code through translation, where a 3DS core would be far too slow to judge, and the notes already say the x86_64 emulator has no Citra build. The rest of the item (a `.3ds` game with sound and saves, system files, a message where the core cannot run) depends on that result.
- To start: a device (which one is the PO's choice), a 3DS homebrew or other test game you may use, and the answer to whether a Citra libretro build for Android and the hardware rendering LibretroDroid needs exist today (non vérifié: nothing was looked up on the network in this run).
- Then `/vibe:feature 066` puts it back in play, beginning with that spike.
