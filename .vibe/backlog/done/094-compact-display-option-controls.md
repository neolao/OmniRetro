---
status: done
depends_on: [093]
---
# Compact Display Option Controls

## Description
Besides the image filter (item 093), the display settings still show three more vertical lists of radio buttons: HD quality (Low, Medium, High), aspect ratio and picture position (Centred, Top, Bottom). Reuse the compact control chosen in 093 for them so the Display screen is much shorter, in the pause menu and in each console's display settings.

## Acceptance Criteria
- [x] HD quality, aspect ratio and picture position each use the same compact control as the image filter (093) instead of a list of radio buttons, and the Display screen is noticeably shorter than before.
- [x] Each option still offers all its values, the chosen one is visible without opening anything, the choice is saved as before, and the existing rules still hold (HD quality is unavailable while HD mode is off and says why; its notes and the position hint stay shown).
- [x] Touch, gamepad and TV remote all work with a visible focus, and the screen stays readable at font scale 1.3, in French and in English.

## Notes
Code: `settings/DisplayControls.kt` (`display_hd_quality`, `display_aspect`, `display_position`), shared by the pause menu and the console screen. Do not redo the control: take it from 093.

Done on 2026-12-23, checked on the emulator in the pause menu and in a console's settings, by touch and gamepad, in French and English at font scale 1.3. In French, "Format d'image" and "Position de l'image" were cut there, so the title of every settings row, switches included, now wraps onto a second line instead of being cut (`ui/Rows.kt`). Not checked: a real TV remote.
