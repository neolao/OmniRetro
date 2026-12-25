---
status: done
---
# Search A Cover By Name

## Description
The player can look for the cover of one game on ScreenScraper by its name and pick the right one among the covers found. The automatic search only knows games by their content, so it fails for arcade games, most discs and changed files, and the player cannot correct a wrong cover.

## Acceptance Criteria
- [x] The game menu has "Search for a cover" for every game, also one that already has a cover; the entry is absent when covers are off, ScreenScraper is off or the app has no ScreenScraper access.
- [x] The name is filled in with the title of the game, without region or version tags, and can be edited; nothing is asked before the player starts the search.
- [x] The games found on the same console show with their name and cover; picking one makes it the cover of the game, kept like a custom cover, and "Remove custom cover" brings the automatic one back.
- [x] No result, no network, no answer, quota used up and refused access each show a message, and the player can search again or close.
- [x] Only one request goes to ScreenScraper at a time, the automatic search included, and nothing is asked while the daily limit holds.

## Notes
Product Owner, 2026-12-25: "Il faudrait pouvoir faire une recherche manuelle aussi", choice "Par nom, avec choix". API: `jeuRecherche.php` (`recherche`, `systemeid`), up to 30 games by likelihood, https://www.screenscraper.fr/webapi2.php. Related: ADR 052 to 055, item 063 (custom covers).

Tried on 2026-12-25 with the real service and the APK built by GitHub: "metroid" on Game Boy Advance answered in under 10 s, "metal slug" for an arcade game (every console) in about 20 s.
