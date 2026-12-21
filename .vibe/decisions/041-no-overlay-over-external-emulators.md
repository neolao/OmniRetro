---
date: 2026-12-21
status: accepted
---
# No gamepad overlay over external emulators
**Context:** Item 015 wanted OmniRetro to draw its touch gamepad over an external emulator app and send its presses to that app as gamepad inputs.
**Decision:** The item is dropped: an external emulator keeps its own controls. ADR 006's note that item 015 would reuse the touch layout model no longer applies.
**Reason:** On a non-rooted phone an ordinary app cannot send gamepad input to another app. The one credible way found is a virtual gamepad created through Shizuku. The player would have to install Shizuku, start it through wireless debugging (a computer before Android 11), and start it again after every reboot. The Product Owner judged that too costly for the player.
**Rejected alternatives:** An accessibility service, which can only tap the screen and so depends on each emulator's own button layout. A custom keyboard app, with no proof that a game screen receives its keys. The phone acting as a Bluetooth gamepad to itself, which is impossible. Emulators taking input from another app: none found for the listed emulators.
