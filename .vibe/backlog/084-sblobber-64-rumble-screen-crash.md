---
status: todo
depends_on: [053]
---
# Sblobber 64 Rumble Screen Crash

## Description
The Nintendo 64 homebrew Sblobber 64 (World) (N64brew Game Jam 2020) crashes when the player presses A on its "insert your Rumble Pak" screen, seen on the Android emulator. The crash is inside the bundled Nintendo 64 emulator and predates the touch sticks. It must be checked on a real phone and fixed if it happens there too.

## Acceptance Criteria
- [ ] On a real phone, starting Sblobber 64 and pressing A on its Rumble Pak screen either reaches the next screen, or the crash is reproduced and its cause recorded in this item
- [ ] If it crashes on a phone, after the fix the game goes past the Rumble Pak screen and stays playable for at least a minute
- [ ] Another Nintendo 64 game (Kumi-Daiko Beatoff 64) still starts and plays after the fix

## Notes
Raised during item 032 (2026-12-16). On emulator-5554 (x86_64), the game process dies with SIGSEGV in libmupen64plus_next_gles3_libretro_android.so (pc 0x2869a0, GLThread). The same crash at the same address happens with a build from commit cbf795f, before item 032. Not tried on arm64. Leads to check: a core option for the Rumble/controller pak, the core build. If the crash happens only on the x86_64 emulator, record that and close the item.
