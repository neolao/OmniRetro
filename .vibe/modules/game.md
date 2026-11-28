# Module: game
**Role:** Game screen: builds LibretroDroid's `GLRetroView` from a prepared ROM and its core, shows Loading / Running / Error, forwards gamepad input.
**Files:** `app/src/main/kotlin/dev/neolao/omniretro/game/GameActivity.kt`, `app/src/main/jniLibs/` (vendored mGBA core, arm64-v8a and x86_64)
**Exports:** `GameActivity`, `GameActivity.intent(context, prepared)`
**Depends on:** `modules/rom.md`, LibretroDroid 0.14.0
