---
status: in_progress
depends_on: [002]
---
# On-Screen Touch Controls

## Description
Without a gamepad, the user plays with a virtual controller drawn over the game, laid out for the system being played.

## Acceptance Criteria
- [ ] A game started with no gamepad connected shows touch controls matching its system (D-pad, face buttons, shoulders, start/select)
- [ ] Touch controls hide when a gamepad is connected, and come back when it is disconnected
- [ ] Pressing several buttons at once is sent to the game as simultaneous inputs
- [ ] Touch controls offer haptic feedback that the user can turn off

## Notes
The layout model should be reusable by the external-emulator overlay (item 015). Lemuroid uses `lemuroid-touchinput` (PadKit); re-evaluate rather than copy.
