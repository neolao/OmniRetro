---
status: in_progress
depends_on: [008, 054]
---
# Dual Screen And Touch Screen Systems

## Description
Nintendo DS and 3DS games use two screens, the lower one being a touch screen. OmniRetro shows both screens in a usable layout and passes touches on the lower screen to the game.

## Acceptance Criteria
- [ ] A DS or 3DS game shows both screens: stacked in portrait, side by side in landscape
- [ ] Touching the lower screen sends the touch to the game at the matching position
- [ ] The user can swap the screens, or show only one large screen and switch between them with a button
- [ ] The screen layout is a setting for the whole console (Settings › Nintendo DS) and can be overridden per game; the picture keeps the right shape for the chosen layout (PO, 2026-12-08)
- [ ] Touch controls never cover the part of the lower screen the game reads touches from, unless the user placed them there

## Notes
Layout options are exposed by the cores (melonDS, Citra) as core options; check in framing what LibretroDroid passes on (pointer input) and what the cores do themselves. Item 054 pins melonDS DS to top-bottom and hides the layout options (ADR 023), ignoring any stored or imported layout value: this item lifts that pin.
