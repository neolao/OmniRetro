---
date: 2026-12-09
status: accepted
---
# Side bands narrow the picture slot, not the touch split
**Context:** Item 071 lets the player reserve a band on each side of the landscape game screen (5–30% of the content width, per console and per game, off by default) that the picture stays out of.
**Decision:** The bands are two display settings (on/off and width, like HD mode and HD quality) stored wherever the other display fields are; a pure function in `display/` narrows the picture slot to the room between the bands (never widening today's slot), only in landscape with touch controls shown. The touch split and the controls are untouched: the PO decided the bands are independent of the controls, which keep their size and place and may still cover the picture.
**Reason:** The picture is already fitted into its slot by `pictureLayout` (aspect, integer scaling), so narrowing the slot gives "keeps its shape between the bands" for free and keeps display rules out of `touch/`.
**Rejected alternatives:** passing the bands to the touch split (the controls would grow into the freed room, against the PO's choice, and a display rule would live in `touch/`); one combined "off or width" value (a second way of storing an on/off setting beside HD mode/quality).
