---
status: todo
depends_on: [093]
---
# Compact Nintendo DS Layout Controls

## Description
The Nintendo DS display screen shows a vertical radio list for the screen layout (Stacked, Side by side, Big + small, One large screen) once per orientation, plus lists for the small-screen size and the gap. Reuse the compact control chosen in 093 so this screen, one of the longest, is much shorter.

## Acceptance Criteria
- [ ] The screen layout (in Portrait and in Landscape), the small-screen size of Big + small and the gap of Stacked use the compact control instead of radio lists, and the DS display screen is noticeably shorter than before.
- [ ] Every value is still offered, the chosen one is visible without opening anything, the choice is saved as before, and the size and gap options still show only for the layouts that use them.
- [ ] Touch, gamepad and TV remote work with a visible focus, and the screen stays readable at font scale 1.3, in French and in English.

## Notes
Code: `settings/DisplayControls.kt` (`ds_screens_title`, `ds_hybrid_ratio`, `ds_gap`, `dsLayoutLabel`). The same layout choice also appears in the game options screen (`game/GameOptionsScreen.kt`, already a choice dialog): keep both consistent. Depends on 093 for the control.
