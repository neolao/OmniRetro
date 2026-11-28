---
status: todo
depends_on: [007]
---
# Launch Games In External Emulators

## Description
For systems the user prefers to run elsewhere (for example a standalone emulator with better performance), OmniRetro launches the game in an installed external emulator app instead of an embedded core.

## Acceptance Criteria
- [ ] User can choose, per system, between the embedded core and an installed external emulator from a known list
- [ ] Launching a game for such a system opens it directly in the chosen emulator
- [ ] When the chosen emulator is not installed, the user is told which app is missing and the game is not launched
- [ ] An emulator that is not on the known list is not offered

## Notes
Each emulator has its own launch intent (action, extras, URI format); keep one declarative definition per emulator. The save folder (item 004) does not cover external emulators, which manage their own saves.
