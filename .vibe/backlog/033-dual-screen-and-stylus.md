---
status: todo
depends_on: [008, 054]
---
# Dual Screen And Touch Screen Systems

## Description
Nintendo DS and 3DS games use two screens, the lower one being a touch screen. OmniRetro shows both screens in a usable layout and passes touches on the lower screen to the game.

## Acceptance Criteria
- [ ] A DS or 3DS game shows both screens: stacked in portrait, side by side in landscape
- [ ] Touching the lower screen sends the touch to the game at the matching position
- [ ] The user can swap the screens, or show only one large screen and switch between them with a button
- [ ] Touch controls never cover the part of the lower screen the game reads touches from, unless the user placed them there

## Notes
Layout options are exposed by the cores (melonDS, Citra) as core options; check in framing what LibretroDroid passes on (pointer input) and what the cores do themselves.
