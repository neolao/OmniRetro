---
status: done
---
# Top-Aligned Game Picture

## Description
The game picture is always centred vertically, which leaves empty space above and below it in landscape (for example a Nintendo DS side-by-side picture with side bands on). The player wants an option to align the picture to the top of the screen instead; the framing added Bottom too. Asked by the PO on 2026-12-09 from a device screenshot after v0.7.0.

## Acceptance Criteria
- [x] A display setting lets the player choose the vertical position of the picture: centred (today's behaviour, the default), top or bottom
- [x] With "top" (or "bottom"), the picture's top (or bottom) edge sits at the top (or bottom) of the game area; its size and shape do not change
- [x] The setting exists per console with a per-game choice, like the other display settings
- [x] With "centred", the picture is placed exactly as today

## Notes
Settled 2026-12-10 in the framing: Centred, Top and Bottom; both orientations (in portrait the area is the one above the touch controls, so the picture only moves when integer scaling leaves room); also with a gamepad connected; with side bands the picture stays between them; touch controls never move (ADR 028). Related: item 071 (side bands), ADR 026, ADR 027.
