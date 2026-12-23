---
status: in_progress
depends_on: [056]
---
# Touch Controls Editor Without Dragging

## Description
Today a touch control can only be moved by dragging it, found by the UX audit of 2026-12-08 (`.ux/audit/2026-12-08.md` F19, F22). A gamepad or TV-remote user, and a TalkBack user, should be able to edit the layout too.

## Acceptance Criteria
- [ ] With a gamepad or remote, the user can select each touch control in turn and move it with the D-pad
- [ ] TalkBack reads each size or opacity slider with its name and its current value

## Notes
Uses the visual style and gamepad navigation from 056.

## Progress
2026-12-23: code and tests written (Previous / Next, Move with the D-pad, TalkBack move actions, slider names and values). Checked on the emulator in English, portrait: selection, move, edge, Stop, discard question. Left: landscape, French, font scale 1.3, hiding a control with a gamepad, full review, changelog, `.vibe/` and `.ux/` docs, closing.
