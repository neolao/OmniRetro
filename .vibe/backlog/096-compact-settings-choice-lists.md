---
status: todo
depends_on: [093]
---
# Compact Settings Choice Lists

## Description
The Settings tab still uses vertical radio lists for the theme (Light, Dark, Automatic), the game screen orientation (Auto, Landscape, Portrait), when saves are written (Leaving, Closing, Periodic with its interval), the rewind window and the fast forward speed. Reuse the compact control chosen in 093 so the Settings tab is shorter and easier to scan.

## Acceptance Criteria
- [ ] Theme, game screen orientation, save writing, rewind window and fast forward speed use the same compact control as the image filter (093) instead of radio lists, and the Settings tab is noticeably shorter than before.
- [ ] Each setting still offers all its values, the chosen one is visible without opening anything, the choice is saved and applied as before (the theme changes at once), and the explanation notes and the periodic interval choice stay available.
- [ ] Touch, gamepad and TV remote work with a visible focus, and the tab stays readable at font scale 1.3, in French and in English.

## Notes
Code: `settings/ThemeSection.kt`, `settings/OrientationSection.kt`, `settings/SaveWriteSection.kt`, `settings/RewindSection.kt`, `settings/FastForwardSection.kt`. Left out on purpose: the touch profile lists (`settings/TouchProfilesSection.kt`), which grow with the player's own profiles. Depends on 093 for the control.
