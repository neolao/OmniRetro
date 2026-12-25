---
status: in_progress
depends_on: [100]
---
# ScreenScraper Off, On Demand Or Automatic

## Description
The ScreenScraper switch of Settings becomes a choice, so that the player decides when requests go out: Off, On demand (only what the player starts), Automatic (as today, when a game without a cover shows on screen).

## Acceptance Criteria
- [ ] Settings shows the current choice in one row that opens a choice dialog with the three options, each with a line saying what it does.
- [ ] On demand, no request goes to ScreenScraper unless the player starts a search.
- [ ] A player who had the switch on finds Automatic, off finds Off, also after importing an older config if it holds the setting.
- [ ] Off hides the ways to start a search; covers already found stay.

## Notes
Product Owner, 2026-12-25: "On ne peut pas contrôler ni ajuster", choice "Automatique ou manuel".
