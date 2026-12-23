---
status: todo
depends_on: [093]
---
# Compact Display Option Controls

## Description
Besides the image filter (item 093), the display settings still show three more vertical lists of radio buttons: HD quality (Low, Medium, High), aspect ratio and picture position (Centred, Top, Bottom). Reuse the compact control chosen in 093 for them so the Display screen is much shorter, in the pause menu and in each console's display settings.

## Acceptance Criteria
- [ ] HD quality, aspect ratio and picture position each use the same compact control as the image filter (093) instead of a list of radio buttons, and the Display screen is noticeably shorter than before.
- [ ] Each option still offers all its values, the chosen one is visible without opening anything, the choice is saved as before, and the existing rules still hold (HD quality is unavailable while HD mode is off and says why; its notes and the position hint stay shown).
- [ ] Touch, gamepad and TV remote all work with a visible focus, and the screen stays readable at font scale 1.3, in French and in English.

## Notes
Code: `settings/DisplayControls.kt` (`display_hd_quality`, `display_aspect`, `display_position`), shared by the pause menu and the console screen. Do not redo the control: take it from 093.
