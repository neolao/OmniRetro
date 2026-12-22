---
status: done
depends_on: [007, 010]
---
# Android TV Interface

## Description
On an Android TV, OmniRetro shows a remote-friendly library and plays with a gamepad, as Lemuroid does.

## Acceptance Criteria
- [x] The app appears in the Android TV launcher and its library is fully usable with a remote's D-pad
- [x] Games launch and are played with a gamepad, with no touch controls shown
- [x] Settings, including the save folder, can be changed with the remote

## Notes
Lemuroid kept separate mobile and TV trees that imported each other (item 017); share screens or logic without that coupling. Lowest priority: confirm it is still wanted before starting.

## Outcome
Done on 2026-12-22, same screens as the phone (no separate TV tree). Product Owner decisions: without a gamepad the game waits with a message; our own folder browser when Android's is missing (ADR 042); touch settings hidden on a TV, Game vibration kept for the gamepad; Open ROM and the config import and export hidden without a system picker; 32-bit devices are item 092, right after.
Checked on a Google TV emulator (Android 16) and a phone emulator (Android 10). Not checked: a real TV, TVs older than Android 16, opening a game of our folder browser in another emulator app, a USB drive.
Left out: the 24 dp gutters of `.ux/style.md` on tablet and TV (16 dp is written in many places).
