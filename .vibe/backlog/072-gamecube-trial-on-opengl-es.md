---
status: in_progress
---
# GameCube Trial On OpenGL ES

## Description
A trial app runs GameCube games with the Dolphin libretro core inside OmniRetro, on OpenGL ES, so that the Product Owner judges on their own phone whether it is fast enough to keep. Nothing is released: the trial installs beside OmniRetro.

## Acceptance Criteria
- [ ] A GameCube homebrew starts from the library and shows its picture on the emulator, or the exact reason why it cannot is written here.
- [ ] A trial APK installs beside the released app, without touching its data, and lists GameCube games of a ROM folder named like the console.
- [ ] A GameCube game of the Product Owner starts with sound and answers to a gamepad and to touch controls.
- [ ] The Product Owner's verdict (speed, picture faults, heat) is written here and decides whether GameCube joins the app, waits for Vulkan (item 104) or is dropped.

## Notes
Product Owner, 2026-12-25: "Je veux tester B puis C" (B: Dolphin inside OmniRetro without Vulkan; C: with Vulkan).
- Checked on 2026-12-25: https://buildbot.libretro.com/nightly/android/latest/ has `dolphin_libretro_android.so.zip` for arm64-v8a (6.1 MB) and x86_64 (6.6 MB), built the same day; the armeabi-v7a one is from 2026-08-18 and its CI job is commented out. Repository libretro/dolphin is active (update to 2612).
- Its info file: extensions gcm, iso, wbfs, ciso, gcz, elf, dol, dff, tgc, wad, rvz, m3u, wia; `needs_fullpath`; hardware API Vulkan >= 1.0 or OpenGL ES >= 3.0; needs Dolphin's `Sys` folder in `system/dolphin-emu`; IPL (BIOS) optional.
- LibretroDroid: `RETRO_ENVIRONMENT_GET_PREFERRED_HW_RENDER` answers OpenGL ES 3, and a shared GL context exists (`sharedcontext.cpp`). Not verified: whether Dolphin's rendering thread works with it.
- The emulator cannot judge speed. The Product Owner starts their own games.
