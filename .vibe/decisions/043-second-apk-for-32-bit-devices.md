---
date: 2026-12-22
status: accepted
---
# A second APK for 32-bit devices
**Context:** Some Android devices, TVs mostly, run a 32-bit Android and refuse an APK that only holds 64-bit cores. The 64-bit APK already weighs 97 MB.
**Decision:** Each release publishes two APKs with the same application id, key and version: `OmniRetro-<tag>.apk` (arm64-v8a and x86_64, name unchanged because installed versions look for it) and `OmniRetro-<tag>-32bit.apk` (armeabi-v7a). The Gradle property `omniretro.32bit` switches the packaged ABIs; the release job builds and checks both APKs before it publishes anything. The in-app update takes the 32-bit one on a device without a 64-bit ABI. Every console stays available there; the built-in emulator warns before a Nintendo 64, PSP or Nintendo DS game.
A save state written by a 32-bit process is tagged as such, and refused at the other width, for every core whose states were not seen loading both ways.
**Reason:** Phones download nothing more, a TV downloads only its own cores, and the task names used by CI and the signing checks do not change. Genesis Plus GX states hold pointers: loading one at the other width crashed the app at every launch of the game.
**Rejected alternatives:** One APK for every device (about 35 MB more for everyone; the Product Owner chose two); product flavors (every task is renamed, so the signing check on `packageRelease` would no longer fire); ABI splits (they cannot group arm64-v8a and x86_64 in one APK).
