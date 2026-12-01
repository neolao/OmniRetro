---
date: 2026-12-01
status: accepted
---
# The touch layout is Android-free and emits neutral pad buttons
**Context:** Item 008 draws GBA touch controls over the game screen, and item 015 will draw the same touch gamepad over external emulator apps, where there is no LibretroDroid view to send keys to.
**Decision:** The layout, the split of the screen between picture and controls, the hit test (current finger positions to pressed pad buttons) and the gamepad-presence rule live in an Android-free `touch` package that outputs a neutral pad-button set; only the game screen maps those buttons to LibretroDroid key and D-pad events.
**Reason:** The model is reused as is by item 015 with another output, and the whole input logic is tested on the JVM.
**Rejected alternatives:** A per-finger capture state machine (only needed if the D-pad kept a finger that left it, which the Product Owner declined); a pre-baked hit grid (to rebake at every move or resize of item 009, with no gain since the D-pad still needs angles); Lemuroid's PadKit library (ties the model to Android views and to its own radial layouts).
