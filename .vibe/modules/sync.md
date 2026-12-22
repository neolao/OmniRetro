# Module: sync
**Role:** Optional sync of saves and save states (ADR 044). `main` holds only the `SaveSync` interface (a notice for the library, `beforeGame`, `syncAll`, a settings group); each flavor gives `saveSyncOf(context)` and `UPDATED_FROM_RELEASES`: null and true in `standard`, Google Drive and false in `drive`. The rest is the `drive` flavor. Pure part, tested on the JVM: the decision per file from the MD5 here, on Drive and after the last sync (`decideSync`), the run over the files one by one (`runSync`), the local side under the save lock (`LocalSaves`: never replaces a file changed since it was compared, keeps the save it replaces and the loser of a conflict), the record of the last sync (`SyncRecord`, only valid for one save folder), Drive over HTTP (`DriveSaves`: one token and one listing per sync, untrusted names filtered, resumable uploads, contents checked by MD5), the sign-in by code (`GoogleSignIn`), and the holder of the state and of the single running sync (`DriveSyncer`). Android part: `DriveSync` (save folder, notices, toast when a game starts after a problem) and `DriveSection` (settings group).
**Files:** `app/src/main/kotlin/dev/neolao/omniretro/sync/SaveSync.kt`, `app/src/standard/kotlin/dev/neolao/omniretro/sync/Flavor.kt`, `app/src/drive/kotlin/dev/neolao/omniretro/sync/` (`Flavor.kt`, `SyncDecision.kt`, `SyncRun.kt`, `SyncRecord.kt`, `LocalSaves.kt`, `Http.kt`, `GoogleSignIn.kt`, `DriveSaves.kt`, `DriveAccountFile.kt`, `DriveSyncer.kt`, `DriveSync.kt`, `DriveSection.kt`)
**Exports:** `SaveSync`, `saveSyncOf(context)`, `UPDATED_FROM_RELEASES`
**Depends on:** `modules/save.md` (`readSave`, `writeSave`, `keepPreviousSave`, `saveNames`, `saveLock`), `modules/folder.md`, `modules/settings.md` (`saveRoot`)

```mermaid
flowchart LR
  MainActivity -->|before a game, on return| SaveSync
  SaveSync -. standard .-> none[nothing]
  SaveSync -. drive .-> DriveSync --> DriveSyncer --> runSync
  runSync --> LocalSaves --> folder[(save folder)]
  runSync --> DriveSaves --> drive[(Google Drive)]
  DriveSyncer --> GoogleSignIn
```
The diagram shows who calls whom, and where the two flavors part.
