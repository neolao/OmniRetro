---
status: done
depends_on: [078]
---
# Memory Grows While Rewind Is On

## Description
While rewind is on, the game process keeps taking more memory as the game runs, on every console, until it can run out and crash. Seen on 2026-12-13 on the emulator: a Game Boy Advance game went from 196 MB to 444 MB of resident memory in 90 seconds with rewind on, and stayed flat at about 168 MB with rewind off; the WonderSwan core once aborted with "Scudo ERROR: internal map failure (NO MEMORY)" inside `retro_serialize`, called for a rewind snapshot. Rewind keeps only a 10-second window, so its memory should stop growing once the window is full.

## Acceptance Criteria
- [x] With rewind on, a game's memory stops growing once the rewind window is full and stays within the rewind budget plus the game's own memory, over at least five minutes of play
- [x] With rewind on, playing a Game Boy Advance game for ten minutes on the emulator does not crash
- [x] Rewinding still works after the fix (holding the rewind button goes back in time)

## Notes
Found while checking item 050. The growth follows the snapshot rate (about ten memory maps added per second, `/proc/<pid>/maps`), so look first at what each snapshot allocates and keeps: `RewindDriver` (`view.serializeState()` every 6 frames), the `RewindBuffer` ring, and LibretroDroid's `serializeState` (native buffer or JNI array). Measure with `adb shell cat /proc/<pid>/status` (VmRSS) on the `:game` process, with rewind on and off.

Root cause found on 2026-12-13: LibretroDroid 0.14.0 `LibretroDroid::serializeState()` allocates `new int8_t[size]` and the JNI wrapper `Java_com_swordfish_libretrodroid_LibretroDroid_serializeState` copies it into a Java array without ever freeing it, so every rewind snapshot leaks a whole state in native memory (dumpsys meminfo: Native Heap grew about 1.8 MB/s on a GBA game while the Java heap levelled off). Upstream fixed it only in the development version (commit aa8a84ca, the standalone-session migration). The PO chose to fork LibretroDroid from that version: item 078 switches OmniRetro to the fork; this item then checks the memory stays flat and closes.

## Done
Closed on 2026-12-13 by item 078 (the engine now comes from our fork, where `serializeState` no longer leaks). Measured on the emulator, Astro Boy (GBA) with rewind on, `:game` process sampled every minute for 10 minutes (`/proc/<pid>/status` VmRSS and `dumpsys meminfo` Native Heap): Native Heap 27864 → 27900 kB, VmRSS 227040 → 238608 kB peak at minute 2, then level at about 235000 kB; no crash in the crash log. On 0.14.0 the same kind of game went from 196 MB to 444 MB in 90 seconds. Rewind restoring snapshots was checked during item 078.
