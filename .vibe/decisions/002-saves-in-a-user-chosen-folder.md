---
date: 2026-11-29
status: accepted
---
# Saves in a user-chosen folder through a pure folder port
**Context:** Item 004 moves saves to a folder picked with the system folder picker (Storage Access Framework), synced by Syncthing with a RetroArch-based handheld, while keeping decision 001's guarantee that a save is always the old or the new content.
**Decision:** The save protocol lives in pure code over a small folder port with two adapters (app-private `java.io.File`, and the picked tree through `DocumentsContract`). Since SAF cannot rename over a file, a write is: temp written and synced, old renamed to a backup, temp renamed to the save, backup deleted; every read first restores the backup when the save is missing. Scratch files start with `.syncthing.` so Syncthing never syncs them. A save changed by another device during the session is never replaced: the session's bytes are set aside in the app. Saves live at `<system>/<opened file name>.srm` in both folders; a folder that fails a write probe at pick time is refused.
**Reason:** The multi-step protocol is the most fragile code of the item and must be tested on the JVM with injected failures; the same port serves the BIOS and config folders planned later.
**Rejected alternatives:** One store class per backend with the protocol inside the SAF class (untestable without a device, copied again for config files); the protocol as interpreted data (a small operation language for little gain); truncate-and-write on the existing document (a failed write leaves a partial save).
