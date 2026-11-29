# Module: game
**Role:** Game screen: builds LibretroDroid's `GLRetroView` from a prepared ROM and its core, loads the game's save RAM before starting the core and writes it whenever the screen is left (Back waits for the write), shows Loading / Running / Error / save-problem screens, forwards gamepad input.
**Files:** `app/src/main/kotlin/dev/neolao/omniretro/game/GameActivity.kt`, `app/src/main/jniLibs/` (vendored mGBA core, arm64-v8a and x86_64)
**Exports:** `GameActivity`, `GameActivity.intent(context, rom, gameName)`
**Depends on:** `modules/rom.md`, `modules/save.md`, LibretroDroid 0.14.0
