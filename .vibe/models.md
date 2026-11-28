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
