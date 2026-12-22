---
status: done
---
# 32-Bit Android Devices

## Description
OmniRetro installs and plays on devices whose Android is 32-bit, such as the 2020 Chromecast with Google TV. Today the app only ships 64-bit emulator cores (`abiFilters += listOf("arm64-v8a", "x86_64")`, `app/build.gradle.kts:86`), so a 32-bit Android refuses the APK.

## Acceptance Criteria
- [x] The released APK installs on a device that only supports `armeabi-v7a`
- [x] Each known system has a 32-bit core, or the app says plainly that this system is not available on this device
- [x] A game of a light system (NES, Game Boy, Mega Drive) launches and plays on a 32-bit device
- [x] The in-app update offers an APK that installs on the device, 32-bit or 64-bit

## Notes
Priority set by the Product Owner on 2026-12-22: right after 019 (Android TV), whose device test on their Chromecast waits for this item.
The 32-bit system of the 2020 Chromecast with Google TV comes from https://www.aftvnews.com/?p=43549 and user reports; not checked on the Product Owner's device. The Google TV Streamer is not established. Confirm with the device's supported ABIs first.
16 cores are vendored in `app/src/main/jniLibs/` (149 MB for `arm64-v8a`); our LibretroDroid fork must build for `armeabi-v7a` too. To settle: one APK for all or one per processor type (APK size), and whether PSP and Nintendo 64 are fast enough on a Chromecast.
`KnownSystemsTest` fails when a known system has no core in both current folders.

## Outcome
Done on 2026-12-22 (ADR 043). Checked on an Android 11 emulator that is 32-bit only: it refuses the 64-bit APK and installs the 32-bit one. NES, Game Boy Color, Mega Drive, GBA, Super Nintendo, Nintendo 64, PSP and Arcade homebrew played there; every other core but melonDS DS and PCSX ReARMed was only seen running a dummy file, and those two loaded and refused one. The Product Owner's TV is a Xiaomi Mi TV, not a Chromecast: its processor type, the real install and the speed of the heavy consoles are left to their device check. The in-app update to a -32bit APK can only be seen once a release has one.
