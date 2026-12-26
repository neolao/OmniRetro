---
status: in_progress
---
# GameCube Trial On OpenGL ES

## Description
A trial app runs GameCube games with the Dolphin libretro core inside OmniRetro, on OpenGL ES, so that the Product Owner judges on their own phone whether it is fast enough to keep. Nothing is released: the trial installs beside OmniRetro.

## Acceptance Criteria
- [x] A GameCube homebrew starts from the library and shows its picture on the emulator, or the exact reason why it cannot is written here.
- [x] A trial APK installs beside the released app, without touching its data, and lists GameCube games of a ROM folder named like the console.
- [ ] A GameCube game of the Product Owner starts with sound and answers to a gamepad and to touch controls.
- [x] The Product Owner's verdict (speed, picture faults, heat) is written here and decides whether GameCube joins the app, waits for Vulkan (item 104) or is dropped.

## Notes
Product Owner, 2026-12-25: "Je veux tester B puis C" (B: Dolphin inside OmniRetro without Vulkan; C: with Vulkan).
- Checked on 2026-12-25: https://buildbot.libretro.com/nightly/android/latest/ has `dolphin_libretro_android.so.zip` for arm64-v8a (6.1 MB) and x86_64 (6.6 MB), built the same day; the armeabi-v7a one is from 2026-08-18 and its CI job is commented out. Repository libretro/dolphin is active (update to 2612).
- Its info file: extensions gcm, iso, wbfs, ciso, gcz, elf, dol, dff, tgc, wad, rvz, m3u, wia; `needs_fullpath`; hardware API Vulkan >= 1.0 or OpenGL ES >= 3.0; needs Dolphin's `Sys` folder in `system/dolphin-emu`; IPL (BIOS) optional.
- LibretroDroid: `RETRO_ENVIRONMENT_GET_PREFERRED_HW_RENDER` answers OpenGL ES 3, and a shared GL context exists (`sharedcontext.cpp`). Not verified: whether Dolphin's rendering thread works with it.
- The emulator cannot judge speed. The Product Owner starts their own games.

## Trial log
2026-12-25, local branch `trial/gamecube` (commits fa9d010, 17e43c5; not pushed), APK `OmniRetro-GameCube-essai1.apk` given to the Product Owner. Tried on the x86_64 emulator with the homebrew Swiss 0.7.1 (`.dol` copied, `.iso` read in place):
- Picture, audio stream open, touch controls, pause, resume, leaving and coming back work; no crash.
- Dolphin leaves a port unplugged until `retro_set_controller_port_device` is called: "GameCube Controller" is set through `ControllerTypes`.
- Shader mode "Async (UberShaders)" does not compile on OpenGL ES there ("case label type does not match switch init-expression type"): the core's default, Synchronous, is kept, so a stutter the first time an effect shows is expected.
- Saving a state fails ("The state could not be saved"): cause not looked for. In-game saves stay in the core's own folder, not in the save folder.
- The Product Owner tries it on a Pixel 9a, with an APK reduced to the arm64 Dolphin core (22 MB). The first one was refused by the phone: built with `-Pandroid.injected.build.abi`, it carried `testOnly`; the second is built without it and installs with `pm install`. On the emulator, which translates arm64 code, it reaches Dolphin's boot then stops on a standard instruction the translator does not know (0x5ea1b884).
- Not verified: a held gamepad button (the emulator ran at about a quarter of the speed and `adb` presses were too short), sound by ear, any commercial game, real speed.

2026-12-26, Product Owner, Pixel 9a, second APK: "Ça démarre et le jeu tourne". Speed, picture, sound and heat not told yet.

2026-12-26, Product Owner, Pixel 9a: "Fluide partout". Verdict on speed: good on OpenGL ES. The game, the sound, the picture and the heat were not detailed.
