# Ubiquitous Language

## ROM
A game file picked by the user (`.gba`, or a `.zip` holding one). It is copied into the app's cache before a core runs it.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`, `app/src/main/kotlin/dev/neolao/omniretro/MainActivity.kt`_

## Core
An emulator for one system, bundled in the app as a native library and run embedded through LibretroDroid. Each supported ROM extension maps to one core.
**Do not confuse with:** an external emulator (a separate app, not yet supported).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/GameActivity.kt`_

## Save (in-game save, save RAM)
The battery-backed memory a game writes itself, stored as `<game name>.srm`, named after the file the user opened (the zip's name for a zip), as RetroArch does. OmniRetro loads it before the game starts and writes it whenever the game screen is left.
**Do not confuse with:** a save state (a snapshot of the whole emulator, backlog item 005).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/save/SaveStore.kt`, `app/src/main/kotlin/dev/neolao/omniretro/save/SaveName.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/GameActivity.kt`_
