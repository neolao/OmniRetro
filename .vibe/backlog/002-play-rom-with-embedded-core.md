---
status: in_progress
---
# Play A ROM With An Embedded Core

## Description
First playable path: the user picks a ROM file and OmniRetro runs it inside the app with LibretroDroid and a bundled Libretro core. One system is enough to prove the pipeline; the others come with item 013.

## Acceptance Criteria
- [ ] User can pick a Game Boy Advance ROM (`.gba`, or a `.zip` holding one) through the system file picker and the game starts on screen with sound
- [ ] A file whose extension no bundled core supports is refused with a message naming the file
- [ ] A corrupt ROM shows an error screen instead of crashing the app
- [ ] Pressing Back, also while the game is still loading, closes the game screen

## Notes
LibretroDroid (`com.github.Swordfish90:libretrodroid`), core `mgba` bundled as a native library (Lemuroid's `bundle` flavor). No in-game controls yet: a connected gamepad mapped by default is enough to check it runs. Lemuroid lesson 003: the loading flag must be reset in a `finally`. Re-examine Lemuroid's choices (Dagger, separate cores submodule) instead of copying them.
