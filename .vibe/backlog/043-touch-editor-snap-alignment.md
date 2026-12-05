---
status: in_progress
depends_on: [029]
---
# Touch Editor Snap Alignment

## Description
While dragging a control in the touch controls editor, it snaps to alignment guides so the player can line up buttons neatly. Without it, aligning two buttons by hand is imprecise.

## Acceptance Criteria
- [ ] While dragging a control, its centre snaps to the horizontal or vertical centre of another visible control when within a small distance, and a guide line shows the alignment.
- [ ] Snapping also applies to the edges of the touch area and its centre lines.
- [ ] Moving the finger beyond the snap distance releases the control, so it can still be placed freely.
- [ ] A snapped position stays inside the touch area and out of the edit panel, and is stored in the custom layout like any moved control.

## Notes
Pure rule in `touch/` (`moved`/`clearOf` neighbours) with the drag handling in `TouchEditor`; unit-tested on the JVM. Snap threshold to be chosen in dp so it feels the same on every screen.
