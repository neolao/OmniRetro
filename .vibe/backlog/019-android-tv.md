---
status: todo
depends_on: [007, 010]
---
# Android TV Interface

## Description
On an Android TV, OmniRetro shows a remote-friendly library and plays with a gamepad, as Lemuroid does.

## Acceptance Criteria
- [ ] The app appears in the Android TV launcher and its library is fully usable with a remote's D-pad
- [ ] Games launch and are played with a gamepad, with no touch controls shown
- [ ] Settings, including the save folder, can be changed with the remote

## Notes
Lemuroid kept separate mobile and TV trees that imported each other (item 017); share screens or logic without that coupling. Lowest priority: confirm it is still wanted before starting.
