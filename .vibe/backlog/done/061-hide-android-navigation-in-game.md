---
status: done
---
# Hide Android Navigation In Game

## Description
On a handheld, the Android navigation bar (back, home, recents) stays on screen over the bottom of the game picture while playing (seen on a photo of the app running on a gaming handheld). The game screen should hide the system bars so the picture uses the whole screen.

## Acceptance Criteria
- [ ] While a game runs, the Android navigation bar and the status bar are hidden, in portrait and in landscape, and the picture is not covered
- [ ] A swipe from the screen edge shows the bars briefly, then they hide again
- [ ] Opening the pause panel, the touch controls editor and the error screens keeps working, and the library, Settings and setup screens keep their system bars
- [ ] The touch controls and the picture stay clear of display cutouts

## Notes
Applies to the game screen only (GameActivity, which is always dark). The gamepad Back key must still open the pause panel. Check on the emulator in both orientations and, if possible, on a handheld.
