# Ubiquitous Language

## ROM
A game file picked by the user (`.gba`, or a `.zip` holding one). It is copied into the app's cache before a core runs it.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`, `app/src/main/kotlin/dev/neolao/omniretro/MainActivity.kt`_

## Core
An emulator for one system, bundled in the app as a native library and run embedded through LibretroDroid. Each supported ROM extension maps to one core.
**Do not confuse with:** an external emulator (a separate app, not yet supported).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/GameActivity.kt`_
