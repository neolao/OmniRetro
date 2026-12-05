---
status: in_progress
depends_on: [036]
---
# No Crash Screen After A Force Stop

## Description
Force-stopping OmniRetro from Android's settings while a game runs leaves the crash marker behind, so the next launch says the game "stopped unexpectedly" although nothing crashed (reproduced on the emulator on 2026-12-05 with `am force-stop`).

## Acceptance Criteria
- [ ] After a force stop during a game, the next launch shows no crash screen and the marker is cleared
- [ ] A real native crash of the game process still shows the crash screen
- [ ] On Android versions without exit reasons (before 11), the current behaviour is kept

## Notes
Android 11+ (API 30) reports why the `:game` process ended through `ActivityManager.getHistoricalProcessExitReasons` (`REASON_CRASH_NATIVE`, `REASON_CRASH`, `REASON_USER_REQUESTED`…).
