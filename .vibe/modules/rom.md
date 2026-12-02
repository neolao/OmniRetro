# Module: rom
**Role:** Pure (no Android types) resolution of a picked file into a playable ROM in a target folder: single platform table (extension → system folder name, core, screen kind, handheld or television, and the game's native picture size, since the core geometry is not exposed), zip extraction without path escape, one shared rule for a zip's game (first playable entry) and for what makes a zip corrupt, typed failures.
**Files:** `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`
**Exports:** `Core` (with its persisted `id`, written in every save state), `KNOWN_SYSTEMS`, `ScreenKind`, `screenOf(system)`, `GameSize` (`aspect`), `gameSizeOf(system)`, `RomResolution` (`Prepared`, `Failure.Unsupported|CorruptZip|Empty|Unreadable`), `resolveRom(displayName, input, targetDir)`, `prepareRom(displayName, openStream, targetDir, onError)`, `Platform`, `platformOf(fileName)`, `isZip(fileName)`, `readZipGame(input, read): ZipGame`
**Depends on:** none
