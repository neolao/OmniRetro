---
status: todo
---
# Switch To Our LibretroDroid Fork

## Description
OmniRetro uses LibretroDroid 0.14.0, whose save-state copy leaks native memory on every call (item 077); the fix only exists in LibretroDroid's development version, which also replaces the `GLRetroView` custom view with a standalone session (upstream commit aa8a84ca, "Migrate libretrodroid to use a standalone session instead of a custom view", 2026-12-08). The PO wants our own fork, started from that development version, so that OmniRetro can carry its own changes to it later: fork Swordfish90/LibretroDroid to the PO's GitHub account (neolao/LibretroDroid), add it to OmniRetro as a git submodule built with the app (NDK here and in CI), and move the game screen to the new session API with everything working as before.

## Acceptance Criteria
- [ ] OmniRetro builds LibretroDroid from the fork's source (git submodule), locally and in CI, and no longer depends on the published 0.14.0 artifact
- [ ] Every system that played before still starts with picture, sound, touch controls and gamepad, and saves, save states, rewind, fast forward, display changes, the Nintendo DS layouts and stylus, and the WonderSwan orientation work as before
- [ ] The release APK still builds and is signed in CI

## Notes
Decided by the PO on 2026-12-13 while framing item 077: fork from the development version (not a patched 0.14.0), GitHub fork + git submodule, split from 077 so that 077 then only verifies and closes the memory leak.
