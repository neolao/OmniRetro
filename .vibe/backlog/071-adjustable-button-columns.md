---
status: todo
---
# Adjustable Touch Control Columns

## Description
In landscape the player can reserve a band on the left and on the right of the screen for the touch controls, and choose their width; the game picture then stays between the two bands, never under a button. This applies to every console. Asked by the PO on 2026-12-09 while the DS landscape fix (picture under the controls) was in review.

## Acceptance Criteria
- [ ] In landscape, a setting lets the player turn on control columns and choose their width; with columns on, no touch control is drawn over the game picture
- [ ] The picture keeps its shape and fills the space left between the two columns
- [ ] The setting works for every console, with the console default and a per-game choice like the other display settings
- [ ] With columns off, the picture behaves as today (DS: as large as its shape allows, controls drawn over it)

## Notes
Open: whether the columns setting also exists in portrait (a band below the picture), and whether it belongs with the touch profiles (per orientation) or with the display settings. Related: item 069 (DS touch layout per screen layout), ADR 026.
