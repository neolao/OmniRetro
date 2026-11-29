# Module: save
**Role:** Pure (no Android types) storage of a game's save RAM (`.srm`): file naming after the opened file, read with typed results that never mistake an unreadable file for a missing one, atomic write (temp file, sync, rename), and a session that skips unchanged or empty saves.
**Files:** `app/src/main/kotlin/dev/neolao/omniretro/save/SaveName.kt`, `app/src/main/kotlin/dev/neolao/omniretro/save/SaveStore.kt`
**Exports:** `gameName(displayName)`, `saveFileName(gameName)`, `readSave(file): SaveRead`, `writeSave(file, bytes): SaveWrite`, `SaveSession`, `saveLock` (process-wide mutex serializing save reads and writes)
**Depends on:** `modules/rom.md` (`baseName`)
