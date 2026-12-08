---
status: todo
---
# DS Touch Layout Per Screen Layout

## Description
On the Nintendo DS, a touch layout the player edited is kept per system and orientation only, so a layout made in one screen layout is reused in another. Seen on 2026-12-09: a Switch screen button added in One large screen stays visible in Stacked, and L/R placed below a one-screen picture end up on the lower screen when the layout goes back to Stacked.

## Acceptance Criteria
- [ ] The Switch screen touch button is shown only while the layout in force is One large screen
- [ ] A touch layout edited in one DS screen layout is not applied to another screen layout (Stacked, Side by side, One large screen each keep their own, or fall back to the default placement)
- [ ] Existing saved DS layouts keep working: a layout saved before this change applies to the screen layout it was made in, or the player is not left with controls over the lower screen

## Notes
Related: items 033 (done), ADR 024, touch profiles (030). Decide in framing whether the key becomes system + orientation + DS screen layout, or whether layouts are adapted.
