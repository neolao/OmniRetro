---
status: done
---
# Touch Opacity Per Orientation

## Description
The opacity of the touch controls is one global value today (set in the touch controls editor). The player wants a separate opacity for portrait and for landscape, since in landscape the controls are drawn over the game picture. Asked by the PO on 2026-12-09 after v0.7.0.

## Acceptance Criteria
- [x] The touch controls editor's Opacity slider sets the opacity of the orientation being edited only
- [x] Changing the opacity in landscape leaves the portrait opacity unchanged, and the reverse
- [x] The game uses the opacity of the current orientation, and switches when the screen rotates
- [x] An opacity saved before this change applies to both orientations until the player changes one

## Notes
Today the value is the global `touch_opacity` setting (0.1–1, default 1). Settled 2026-12-10 in the framing: the opacity is per touch profile (profiles are per system and orientation), a copied profile keeps it, a blank one and every profile without its own use the previously saved global value (ADR 029). Related: item 074 (top-aligned picture), item 071 (side bands).
