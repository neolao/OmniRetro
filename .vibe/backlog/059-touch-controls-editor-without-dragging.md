---
status: todo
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
