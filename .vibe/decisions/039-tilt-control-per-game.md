---
date: 2026-12-19
status: accepted
---
# Tilt control per game
**Context:** Item 089 lets the phone's tilt drive the D-pad or the left analog stick, set per game with its own sensitivity.
**Decision:** The setting is its own per-game value (`GameOverrides.tilt`: control and full-press angle), stored and shared with the game's overrides but apart from the display fields; the neutral is taken from the game rotation vector at game start, on Recalibrate tilt and on a display rotation, and tilt moves relative to it, the tilted touch control being hidden only when drawn.
**Reason:** Tilt is input, not display, so it stays out of `DisplayOverrides`; each screen edge's angle below the horizon is read from the world-up row of the game rotation matrix, so the phone's heading does not count and the angles never wrap, the neutral's angle being subtracted from the current one; hiding at draw time keeps saved layouts intact. The import preview lists the tilt fields beside the display fields.
**Rejected alternatives:** Fields in `DisplayOverrides` like the WonderSwan console held (ADR 031): a non-display setting in the display model. Neutral retaken at each resume: a player resuming in another position gets a skewed neutral. Tilt sent through the touch pad events: the sensor would depend on touch types for no gain.
