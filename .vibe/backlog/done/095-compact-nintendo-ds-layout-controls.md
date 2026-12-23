---
status: done
depends_on: [093]
---
# Compact Nintendo DS Layout Controls

## Description
The Nintendo DS display screen shows a vertical radio list for the screen layout (Stacked, Side by side, Big + small, One large screen) once per orientation, plus lists for the small-screen size and the gap. Reuse the compact control chosen in 093 so this screen, one of the longest, is much shorter.

## Acceptance Criteria
- [x] The screen layout (in Portrait and in Landscape), the small-screen size of Big + small and the gap of Stacked use the compact control instead of radio lists, and the DS display screen is noticeably shorter than before.
- [x] Every value is still offered, the chosen one is visible without opening anything, the choice is saved as before, and the size and gap options still show only for the layouts that use them.
- [x] Touch, gamepad and TV remote work with a visible focus, and the screen stays readable at font scale 1.3, in French and in English.

## Notes
Code: `settings/DisplayControls.kt` (`ds_screens_title`, `ds_hybrid_ratio`, `ds_gap`, `dsLayoutLabel`). The same layout choice also appears in the game options screen (`game/GameOptionsScreen.kt`, already a choice dialog): keep both consistent. Depends on 093 for the control.

Done on 2026-12-24, checked on the emulator in the Nintendo DS settings: by touch in French, with a simulated gamepad in English, both at font scale 1.3. The value sits under the title, as in the game options: at the end of the row, "Empilés : un écran au-dessus de l'autre" hid the title and the arrow. Not checked: a real TV remote.
