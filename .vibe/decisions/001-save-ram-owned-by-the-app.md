---
date: 2026-11-29
status: accepted
---
# Save RAM is owned by the app, named after the opened file
**Context:** Persisting in-game saves (backlog item 003), with item 004 later moving them to a user-chosen, Syncthing-synced folder shared with RetroArch-based handhelds.
**Decision:** OmniRetro reads and writes the `.srm` itself (LibretroDroid `saveRAMState` / `serializeSRAM`), names it after the file the user opened (zip name for a zip), writes through a temp file then rename, and writes whenever the game screen is left; the core's own save folder is a separate `core-saves` folder.
**Reason:** Only the app can report an unreadable save or a failed write to the user and refuse to overwrite; naming after the opened file matches RetroArch, so the same save works on the phone and the handheld.
**Rejected alternatives:** Letting the core write into the save folder (no error reporting); naming after the ROM inside the zip (differs from RetroArch); writing only on Back (lost when Android kills a backgrounded app).
