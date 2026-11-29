# Data models

## RomResolution
| Variant | Fields | Notes |
|---|---|---|
| Prepared | file: File, core: Core | ROM written in the target folder under its base name |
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
| Written | — | the save replaced the previous file atomically |
| Skipped | — | unchanged, empty, or the session does not write |
| Failed | cause: Exception | the previous file is left intact |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/save/SaveStore.kt`
