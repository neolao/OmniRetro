---
status: in_progress
depends_on: [011, 026]
---
# Core And Display Options Per System And Per Game

## Description
The user can change every option a core declares (region, overclock, colours…), like in RetroArch: a default per system, which a single game can override. A game can also override the display settings: filter and HD mode (item 011), aspect ratio and integer scaling (item 026).

## Acceptance Criteria
- [ ] The settings list, per system, every option its core declares, with its current value and the allowed values
- [ ] A value changed for a system applies to every game of that system at their next start
- [ ] From the in-game menu, the user can override an option for the current game only; the change applies without restarting when the core allows it, otherwise the user is told a restart is needed
- [ ] From the in-game menu, the user can override the display filter, HD mode, aspect ratio and integer scaling for the current game only
- [ ] User can reset a game's overrides (core and display) back to the system defaults

## Notes
LibretroDroid exposes `getVariables()` and `updateVariables(...)` on the running view. Lemuroid exposed only a hand-picked subset per system (`SystemCoreConfig.exposedSettings`); OmniRetro exposes all of them, by explicit choice of the owner. Options are known only once a core has run: decide in framing how the list is shown for a system never launched.
