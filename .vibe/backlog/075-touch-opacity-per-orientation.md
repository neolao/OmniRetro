---
status: todo
---
# Touch Opacity Per Orientation

## Description
The opacity of the touch controls is one global value today (set in the touch controls editor). The player wants a separate opacity for portrait and for landscape, since in landscape the controls are drawn over the game picture. Asked by the PO on 2026-12-09 after v0.7.0.

## Acceptance Criteria
- [ ] The touch controls editor's Opacity slider sets the opacity of the orientation being edited only
- [ ] Changing the opacity in landscape leaves the portrait opacity unchanged, and the reverse
- [ ] The game uses the opacity of the current orientation, and switches when the screen rotates
- [ ] An opacity saved before this change applies to both orientations until the player changes one

## Notes
Today the value is the global `touch_opacity` setting (0.1–1, default 1). Open questions for the framing: whether it should also be per console or per touch profile, like the layouts (touch profiles are already per system and orientation). Related: item 074 (top-aligned picture), item 071 (side bands).
