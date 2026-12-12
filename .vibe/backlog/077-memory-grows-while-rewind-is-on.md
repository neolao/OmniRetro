---
status: todo
---
# Memory Grows While Rewind Is On

## Description
While rewind is on, the game process keeps taking more memory as the game runs, on every console, until it can run out and crash. Seen on 2026-12-13 on the emulator: a Game Boy Advance game went from 196 MB to 444 MB of resident memory in 90 seconds with rewind on, and stayed flat at about 168 MB with rewind off; the WonderSwan core once aborted with "Scudo ERROR: internal map failure (NO MEMORY)" inside `retro_serialize`, called for a rewind snapshot. Rewind keeps only a 10-second window, so its memory should stop growing once the window is full.

## Acceptance Criteria
- [ ] With rewind on, a game's memory stops growing once the rewind window is full and stays within the rewind budget plus the game's own memory, over at least five minutes of play
- [ ] With rewind on, playing a Game Boy Advance game for ten minutes on the emulator does not crash
- [ ] Rewinding still works after the fix (holding the rewind button goes back in time)

## Notes
Found while checking item 050. The growth follows the snapshot rate (about ten memory maps added per second, `/proc/<pid>/maps`), so look first at what each snapshot allocates and keeps: `RewindDriver` (`view.serializeState()` every 6 frames), the `RewindBuffer` ring, and LibretroDroid's `serializeState` (native buffer or JNI array). Measure with `adb shell cat /proc/<pid>/status` (VmRSS) on the `:game` process, with rewind on and off.
