---
status: done
depends_on: [093]
---
# Compact Settings Choice Lists

## Description
The Settings tab still uses vertical radio lists for the theme (Light, Dark, Automatic), the game screen orientation (Auto, Landscape, Portrait), when saves are written (Leaving, Closing, Periodic with its interval), the rewind window and the fast forward speed. Reuse the compact control chosen in 093 so the Settings tab is shorter and easier to scan.

## Acceptance Criteria
- [x] Theme, game screen orientation, save writing, rewind window and fast forward speed use the same compact control as the image filter (093) instead of radio lists, and the Settings tab is noticeably shorter than before.
- [x] Each setting still offers all its values, the chosen one is visible without opening anything, the choice is saved and applied as before (the theme changes at once), and the explanation notes and the periodic interval choice stay available.
- [x] Touch, gamepad and TV remote work with a visible focus, and the tab stays readable at font scale 1.3, in French and in English.

## Notes
Code: `settings/ThemeSection.kt`, `settings/OrientationSection.kt`, `settings/SaveWriteSection.kt`, `settings/RewindSection.kt`, `settings/FastForwardSection.kt`. Left out on purpose: the touch profile lists (`settings/TouchProfilesSection.kt`), which grow with the player's own profiles. Depends on 093 for the control.

Done on 2026-12-24, checked on the emulator by touch in French and with a simulated gamepad in English, both at font scale 1.3. The theme row and the periodic interval row had no title: "Theme" / "Thème" and "Save interval" / "Intervalle d'écriture" were added. Not checked: a real TV remote.
