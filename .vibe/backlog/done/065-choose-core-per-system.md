---
status: done
---
# Choose The Core Of A System

## Description
When several cores can play the same system (for example melonDS, DeSmuME and NooDS for the Nintendo DS), let the player choose which one runs it, because cores differ in speed, accuracy and features. Today each system has exactly one core, fixed by the app.

## Acceptance Criteria
- [x] On a system's console screen in Settings, the player sees the cores available for that system and which one is in use; a system with a single core shows no choice
- [x] The chosen core is the one that runs the system's games, and the choice is kept after the app restarts
- [x] A save state made with one core is reported as unreadable by another core (never loaded or shown as empty), and the player is told the state belongs to another core
- [x] The player can go back to the app's default core for the system in one step

## Notes
Open questions: one choice per system only, or also per game; what happens to saves (save RAM) when the core changes, since formats can differ between cores (melonDS and DeSmuME for example); per-core display and core options, which today are stored per system; how a second core is bundled (app size, ADR 020/021 tables are one row per system and the core id is written in every save state); whether a core missing for the device's ABI is hidden. Related: rom/RomResolver.kt `Core`, jniLibs/README.md, item 054 (first system with several candidate cores).

## Decisions
- 2026-12-24, Product Owner: first pair Game Boy and Game Boy Color, mGBA beside Gambatte; one choice per console, not per game; the in-game save is shared by both cores (a trial confirmed it); save states stay with the core that made them, with a message naming it. See ADR 051.

## Outcome
Checked on the emulator, in French and English and at font scale 1.3: the pick in the Emulator dialog, the save counter going 0, 1, 2 from Gambatte to mGBA and back, the options list following the core, the overwrite question, the states named after the other emulator, and the message at launch when the game was left in the other one.
