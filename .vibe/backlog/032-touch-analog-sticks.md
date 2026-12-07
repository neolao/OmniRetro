---
status: todo
depends_on: [008, 052, 053, 054]
---
# Touch Analog Sticks

## Description
Systems with analog sticks (Nintendo 64, PlayStation with DualShock, PSP, 3DS) are playable with the touch controls: the virtual gamepad offers analog sticks and the extra buttons these systems need.

## Acceptance Criteria
- [ ] For a system with an analog stick, the touch controls show a virtual stick whose distance from its centre sets the strength of the input, not only its direction
- [ ] Nintendo 64 touch controls include the C buttons and Z trigger; PlayStation ones include L2/R2 and, for DualShock games, two sticks
- [ ] Releasing the stick returns it to the centre and the game receives a neutral input
- [ ] A stick can be placed, resized and hidden like any other button (items 009 and 029)

## Notes
Lemuroid had analog sticks in its touch library (PadKit); re-evaluate rather than copy, as in item 008.
