# Data models

## RomResolution
| Variant | Fields | Notes |
|---|---|---|
| Prepared | file: File, core: Core, system: String | ROM written in the target folder under its base name; system = save subfolder (`gba`) |
| Failure.Unsupported | fileName | no bundled core for the extension, or zip without a supported entry |
| Failure.CorruptZip | fileName | unreadable or truncated zip |
| Failure.Empty | fileName | zero-byte file or entry |
| Failure.Unreadable | fileName | the picked document could not be opened or read |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`

## Core
| Value | Notes |
|---|---|
| MGBA | plays `.gba`; native library `libmgba_libretro_android.so` |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`

## SaveRead
| Variant | Fields | Notes |
|---|---|---|
| Loaded | bytes: ByteArray | existing save content |
| Missing | — | no save yet: the game starts fresh |
| Unreadable | cause: Exception | the file exists but cannot be read; never treated as Missing |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/save/SaveStore.kt`

## SaveWrite
| Variant | Fields | Notes |
|---|---|---|
| Written | — | the save replaced the previous one (old or new, never partial) |
| Skipped | — | unchanged or empty |
| Failed | cause: Exception | the previous save is left intact |
| Conflict | — | the folder's save changed on another device: the session's bytes were set aside |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/save/SaveStore.kt`

## SaveRoot
| Variant | Fields | Notes |
|---|---|---|
| AppStorage | folder: Folder | no folder chosen: app-private `saves/` |
| Chosen | folder: Folder, name: String | the folder the user picked |
| Unavailable | — | a chosen folder that cannot be reached; never replaced by app storage |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/save/SaveRoot.kt`

## SaveOpening
| Variant | Fields | Notes |
|---|---|---|
| Ready | saves: Folder, chosen: Boolean, read: SaveRead | the game's `<system>` folder and its save |
| Unreachable | cause | the chosen folder cannot be used |
| Failed | cause | app storage cannot be used |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/save/SaveOpening.kt`

## CopyReport
| Field | Type | Notes |
|---|---|---|
| copied | List<String> | saves copied into the chosen folder |
| skipped | List<String> | a save of that name was already there |
| failed | List<String> | could not be read or written |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/save/SaveStore.kt`

## SaveOutcome
| Variant | Notes |
|---|---|
| Saved | nothing to show |
| ShowWriteFailed(cause) | show the write-failure screen |
| ShowConflict | show the conflict warning (first conflict of the session) |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/game/GameSaves.kt`
