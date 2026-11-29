# Module: rom
**Role:** Pure (no Android types) resolution of a picked file into a playable ROM in a target folder: single platform table (extension → system folder name and core), zip extraction without path escape, typed failures.
**Files:** `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`
**Exports:** `Core`, `KNOWN_SYSTEMS`, `RomResolution` (`Prepared`, `Failure.Unsupported|CorruptZip|Empty|Unreadable`), `resolveRom(displayName, input, targetDir)`, `prepareRom(displayName, openStream, targetDir, onError)`
**Depends on:** none
