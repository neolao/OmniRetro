---
status: todo
---
# ScreenScraper Covers

## Description
Fetch game covers from ScreenScraper, in addition to libretro thumbnails, so that more games get a cover, matched by the game's content rather than only by its file name.

## Acceptance Criteria
- [ ] The player can turn ScreenScraper on in Settings and enter their ScreenScraper account if the service requires one
- [ ] A game with no libretro cover gets its cover from ScreenScraper, found by its content (CRC), and shows it on the library screens
- [ ] When ScreenScraper is unreachable, over its quota or refuses the account, the app shows a clear message in Settings and the library keeps working with the covers it already has
- [ ] A cover found is kept on the device, so the game is not asked for again until the player clears covers

## Notes
Open questions: ScreenScraper API terms (developer registration, rate and daily quotas, credit to show in the app); whether it also fills game names and other data; order of sources (libretro first or ScreenScraper first); how it combines with 063 (a custom cover always wins). Never log the account password. Related: modules/cover.md.
