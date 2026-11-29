# Module: game
**Role:** Game screen: builds LibretroDroid's `GLRetroView` from a prepared ROM, opens the game's save folder (chosen folder or app storage, never a silent fallback), loads the save before starting the core, writes it whenever the screen is left, and shows Loading / Running / Error / save-problem screens (unreadable save, unreachable folder, write failure with folder choice, conflict); forwards gamepad input. The save flow itself (session, serialize timeout, outcome to show) lives in the Android-free `GameSaves`.
**Files:** `app/src/main/kotlin/dev/neolao/omniretro/game/GameActivity.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/GameSaves.kt`, `app/src/main/jniLibs/` (vendored mGBA core, arm64-v8a and x86_64)
**Exports:** `GameActivity`, `GameActivity.intent(context, rom, gameName)`, `GameSaves`, `SaveOutcome`
**Depends on:** `modules/rom.md`, `modules/save.md`, `modules/folder.md`, `modules/settings.md`, LibretroDroid 0.14.0
