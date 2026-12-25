---
status: in_progress
depends_on: [101]
---
# Search All Missing Covers

## Description
A row in Settings looks for every missing cover of the library on ScreenScraper at once, with its progress and a way to stop. Today a game is only asked when it shows on screen.

## Acceptance Criteria
- [ ] "Search for missing covers" in Settings starts the search for the games that have neither a libretro cover, a found cover nor a custom one.
- [ ] While it runs, Settings shows the number of games done out of the total and a Stop button; stopping keeps the covers found.
- [ ] One request at a time; the search stops at the daily quota and says so, and can be started again later without asking again the games already answered.
- [ ] At the end, Settings says how many covers were found.

## Notes
Product Owner, 2026-12-25: choice "Oui, avec avancement". A large library can take several days because of the daily quota. Whether a game has a libretro cover is only known once its address was tried.
