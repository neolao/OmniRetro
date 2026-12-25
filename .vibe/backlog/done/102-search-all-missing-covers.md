---
status: done
depends_on: [101]
---
# Search All Missing Covers

## Description
A row in Settings looks for every missing cover of the library on ScreenScraper at once, with its progress and a way to stop. Today a game is only asked when it shows on screen.

## Acceptance Criteria
- [x] "Search for missing covers" in Settings starts the search for the games that have neither a libretro cover, a found cover nor a custom one.
- [x] While it runs, Settings shows the number of games done out of the total and a Stop button; stopping keeps the covers found.
- [x] One request at a time; the search stops at the daily quota and says so, and can be started again later without asking again the games already answered.
- [x] At the end, Settings says how many covers were found.

## Notes
Product Owner, 2026-12-25: choice "Oui, avec avancement". A large library can take several days because of the daily quota. Whether a game has a libretro cover is only known once its address was tried.

Tried on 2026-12-25 with the real service and the APK built by GitHub: 29 games in about 5 minutes, 2 covers found, one game without an answer skipped. A game ScreenScraper does not know takes it about 10 s to answer.
