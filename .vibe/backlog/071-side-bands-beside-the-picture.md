---
status: in_progress
---
# Side Bands Beside The Game Picture

## Description
In landscape the player can reserve a side band on the left and on the right of the game screen and choose their width; the game picture then stays between the two bands. The bands only keep the picture out: the touch controls stay where they are and may still cover the picture (PO decision 2026-12-09, ADR 027). This applies to every console. Asked by the PO on 2026-12-09 while the DS landscape fix (picture under the controls) was in review.

## Acceptance Criteria
- [ ] In landscape with the touch controls shown, a setting lets the player turn on side bands and choose their width (5–30% of the content width per side, 15% at first); the touch controls and custom layouts stay where they are and may still cover the picture
- [ ] The picture keeps its shape and fills the space left between the two bands
- [ ] The setting works for every console, off by default, with the console default and a per-game choice like the other display settings
- [ ] With bands off, in portrait, or with a gamepad connected, the picture behaves as today (DS: as large as its shape allows, controls drawn over it)

## Notes
Settled 2026-12-09: landscape only (portrait unchanged); the bands are display settings, not part of the touch profiles (ADR 027). Related: item 069 (DS touch layout per screen layout), ADR 026.
