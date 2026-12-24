---
status: in_progress
---
# Choose The Core Of A System

## Description
When several cores can play the same system (for example melonDS, DeSmuME and NooDS for the Nintendo DS), let the player choose which one runs it, because cores differ in speed, accuracy and features. Today each system has exactly one core, fixed by the app.

## Acceptance Criteria
- [ ] On a system's console screen in Settings, the player sees the cores available for that system and which one is in use; a system with a single core shows no choice
- [ ] The chosen core is the one that runs the system's games, and the choice is kept after the app restarts
- [ ] A save state made with one core is reported as unreadable by another core (never loaded or shown as empty), and the player is told the state belongs to another core
- [ ] The player can go back to the app's default core for the system in one step

## Notes
Open questions: one choice per system only, or also per game; what happens to saves (save RAM) when the core changes, since formats can differ between cores (melonDS and DeSmuME for example); per-core display and core options, which today are stored per system; how a second core is bundled (app size, ADR 020/021 tables are one row per system and the core id is written in every save state); whether a core missing for the device's ABI is hidden. Related: rom/RomResolver.kt `Core`, jniLibs/README.md, item 054 (first system with several candidate cores).

## Blocked
2026-12-23: no console has a second core today, so the choice would never show: each of the 16 libraries in `app/src/main/jniLibs/arm64-v8a` plays its own consoles only. The choice screen, the per-core state and save rules and the per-core options are all needed only once a console has two cores; building them first gives code nobody can use or try, and which second core to add (and its cost in app size) is the Product Owner's call.
- To decide: which console gets a second core first. A candidate that costs no new binary: Game Boy and Game Boy Color with mGBA, already bundled for the Game Boy Advance, next to Gambatte (that mGBA plays them is believed, not checked here). Otherwise a new core adds its size to the APK for every device (about 1 to 30 MB each, to measure), for example DeSmuME next to melonDS on the Nintendo DS.
- The open questions of the notes (one choice per console or per game, what happens to saves when the core changes, per-core display and options) are settled with that first pair, then `/vibe:feature 065` puts the item back in play.
- 2026-12-24: the Product Owner chose the first pair, Game Boy and Game Boy Color with mGBA next to Gambatte. Also decided: one choice per console, not per game; the in-game save is shared by both cores if a trial confirms that both read it; save states stay with the core that made them, with a clear message.

Progress on 2026-12-24 (ADR 051): implemented, all tests pass (2648 standard, 2712 drive). Checked on the emulator in French: the Emulator dialog of the Game Boy lists Gambatte (default) and mGBA, the pick is shown, a Game Boy program runs with mGBA without a border, and the quick save made with Gambatte is announced as another emulator's. Still to check: the resume message (not caught on screen), the save counter with this build (`~/toolchain/test-tools/gb-save-counter`), the slots and the Save states screen, the overwrite question, going back to Gambatte, Game Boy Color, the core options list, English and font scale 1.3. Then: full review, CHANGELOG, README, module docs, close, push.
