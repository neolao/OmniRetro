---
status: todo
---
# Crashes On Older Android Versions

## Description
Android lint reports 7 calls to functions that do not exist on the oldest Android versions the app supports (minSdk 23): cover loading uses `ConcurrentHashMap.newKeySet` (API 24) and the settings file lock uses `File.toPath`, `FileChannel.open` and `StandardOpenOption` (API 26). On Android 6 or 7 these paths would crash the app. They should use APIs available from Android 6.

## Acceptance Criteria
- [ ] `./gradlew lintDebug` reports no NewApi error
- [ ] Covers still load and are cached, and the settings lock still keeps the game and library processes consistent (existing tests pass)
- [ ] A test or lint check fails if an API above minSdk is used again in these files

## Notes
Found during item 047 (lint run: Cover.kt:64,67,70; LockFile.kt:17). Possible fixes: `Collections.newSetFromMap(ConcurrentHashMap())`, `RandomAccessFile(...).channel` or `FileOutputStream(...).channel`. Consider making NewApi lint part of the CI checks.
