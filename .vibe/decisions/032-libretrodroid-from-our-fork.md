---
date: 2026-12-13
status: accepted
---
# LibretroDroid from our fork, reached through one adapter

**Context:** LibretroDroid 0.14.0 leaks a whole save state in native memory on every `serializeState` call (item 077), and rewind calls it ten times a second; upstream fixed it only on its development head (commit aa8a84ca), which also replaces `GLRetroView` with a process-wide `LibretroDroidSession` that has no frame event and no way to draw one frame while stopped. Item 078 moves OmniRetro onto that code.

**Decision:** LibretroDroid is built from our own fork, github.com/neolao/LibretroDroid (public), added as a git submodule at `third_party/LibretroDroid` (with its nested oboe and libretro-common submodules) and built with the app as the `:libretrodroid` Gradle module, NDK and CMake versions pinned and installed in CI. The fork is independent: it carries our changes (building as a subproject of the app, a frames flow, a draw-one-frame call) and does not try to stay mergeable with upstream. In the app, the engine is reached only through one adapter, `game/CoreSession`, shaped the way the game screen uses it (suspend reads returning null on failure, `running`, `frames`, `drawFrame`, key/motion/touch); the gamepad and stylus translation the old view did (`GAMEPAD_KEYS`, A↔B and X↔Y swap, port from the controller number, joystick axes, touch normalisation) is a pure, tested `game/RetroInput`. The controller is still chosen before any state is restored (ADR 021): the session is never created with an initial state.

**Reason:** The leak fix only exists in that code; owning the fork lets the PO change the library later; one adapter keeps every future fork change in one app file and lets the migration happen in steps that each build and run.

**Rejected alternatives:** Patching and vendoring 0.14.0 (the PO wants to build on the development version); consuming the fork through JitPack or a published package (every fork change would need a publication); calling the session directly from `GameActivity` (spreads the singleton over about 64 call sites in a 2300-line activity); a type-state boot sequence over the adapter (guards one call site at the cost of a style the project does not use).
