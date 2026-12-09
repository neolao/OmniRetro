---
status: todo
---
# Top-Aligned Game Picture

## Description
The game picture is always centred vertically, which leaves empty space above and below it in landscape (for example a Nintendo DS side-by-side picture with side bands on). The player wants an option to align the picture to the top of the screen instead. Asked by the PO on 2026-12-09 from a device screenshot after v0.7.0.

## Acceptance Criteria
- [ ] A display setting lets the player choose the vertical position of the picture: centred (today's behaviour, the default) or top
- [ ] With "top", the picture's top edge sits at the top of the game area; its size and shape do not change
- [ ] The setting exists per console with a per-game choice, like the other display settings
- [ ] With "centred", the picture is placed exactly as today

## Notes
Open questions for the framing: landscape only or also portrait (in portrait the picture already sits at the top above the controls); whether "bottom" is offered too; how it combines with side bands (ADR 027) and the touch controls drawn over the picture. Related: item 071 (side bands), ADR 026, ADR 027.
