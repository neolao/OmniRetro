# Ubiquitous Language

## ROM
A game file picked by the user (`.gba`, or a `.zip` holding one). It is copied into the app's cache before a core runs it.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`, `app/src/main/kotlin/dev/neolao/omniretro/MainActivity.kt`_

## Core
An emulator for one system, bundled in the app as a native library and run embedded through LibretroDroid. Each supported ROM extension maps to one core.
**Do not confuse with:** an external emulator (a separate app, not yet supported).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/GameActivity.kt`_

## Save (in-game save, save RAM)
The battery-backed memory a game writes itself, stored as `<system>/<game name>.srm` in the save folder, named after the file the user opened (the zip's name for a zip), as RetroArch does. OmniRetro reads it fresh before the game starts and writes it whenever the game screen is left.
**Do not confuse with:** a save state (a snapshot of the whole emulator, backlog item 005).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/save/SaveStore.kt`, `app/src/main/kotlin/dev/neolao/omniretro/save/SaveName.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/GameSaves.kt`_

## Save folder
Where saves are kept: the folder the user picked in Settings (for example one synced by Syncthing with a handheld), or the app's private storage until one is chosen. Saves sit in one subfolder per system. A chosen folder that cannot be reached is reported, never silently replaced by app storage.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/save/SaveRoot.kt`, `app/src/main/kotlin/dev/neolao/omniretro/settings/SaveFolderChoice.kt`_

## System
The kind of console a game is for, named like the ROM folders of RetroArch-based handhelds (`gba`). It names the save subfolder.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`_

## Set-aside save
The progress of a play session kept in the app when the same game's save was changed on another device meanwhile: the other device's save is kept, the session's bytes go to a file of their own, never overwritten.
**Do not confuse with:** a Syncthing conflict copy (`*.sync-conflict-*`), made by Syncthing and ignored by OmniRetro.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/save/SaveStore.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/GameSaves.kt`_
