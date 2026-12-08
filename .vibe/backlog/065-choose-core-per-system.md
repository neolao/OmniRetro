---
status: todo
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
