---
status: in_progress
---
# 32-Bit Android Devices

## Description
OmniRetro installs and plays on devices whose Android is 32-bit, such as the 2020 Chromecast with Google TV. Today the app only ships 64-bit emulator cores (`abiFilters += listOf("arm64-v8a", "x86_64")`, `app/build.gradle.kts:86`), so a 32-bit Android refuses the APK.

## Acceptance Criteria
- [ ] The released APK installs on a device that only supports `armeabi-v7a`
- [ ] Each known system has a 32-bit core, or the app says plainly that this system is not available on this device
- [ ] A game of a light system (NES, Game Boy, Mega Drive) launches and plays on a 32-bit device
- [ ] The in-app update offers an APK that installs on the device, 32-bit or 64-bit

## Notes
Priority set by the Product Owner on 2026-12-22: right after 019 (Android TV), whose device test on their Chromecast waits for this item.
The 32-bit system of the 2020 Chromecast with Google TV comes from https://www.aftvnews.com/?p=43549 and user reports; not checked on the Product Owner's device. The Google TV Streamer is not established. Confirm with the device's supported ABIs first.
16 cores are vendored in `app/src/main/jniLibs/` (149 MB for `arm64-v8a`); our LibretroDroid fork must build for `armeabi-v7a` too. To settle: one APK for all or one per processor type (APK size), and whether PSP and Nintendo 64 are fast enough on a Chromecast.
`KnownSystemsTest` fails when a known system has no core in both current folders.
