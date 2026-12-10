---
date: 2026-12-10
status: accepted
---
# Picture Position Through The Picture Slot
**Context:** Item 074 adds a display setting placing the game picture vertically: Centred (default), Top or Bottom, per console and per game, in both orientations and with a gamepad.
**Decision:** The position is a display setting applied in the pure picture placement: the picture is aligned to the top, middle or bottom of its slot, and in landscape with touch controls shown the slot is stretched to the full content height when the position is not Centred. The touch split is left alone, as with the side bands (ADR 027).
**Reason:** The landscape slot from the touch split hugs the picture and is already centred, so aligning inside it alone would change nothing; stretching the slot in `display/` keeps display rules out of `touch/`, keeps the picture's size, and Centred stays exactly today's placement.
**Rejected alternatives:** Moving the picture rect in the touch split (puts a display rule in `touch/`, ADR 027); always using the full-height slot in landscape (could shift Centred by a rounding pixel against today).
