---
status: done
---
# ScreenScraper Covers

## Description
Fetch game covers from ScreenScraper, in addition to libretro thumbnails, so that more games get a cover, matched by the game's content rather than only by its file name.

## Acceptance Criteria
- [x] The player can turn ScreenScraper on in Settings and enter the ScreenScraper access there: the developer id and password every call needs, and their own account, optional
- [x] A game with no libretro cover gets its cover from ScreenScraper, found by its content (CRC), and shows it on the library screens
- [x] When ScreenScraper is unreachable, over its quota or refuses the account, the app shows a clear message in Settings and the library keeps working with the covers it already has
- [x] A cover found is kept on the device, so the game is not asked for again until the player clears covers

## Notes
Decided 2026-12-24, see ADR 052: libretro first, covers only, the access typed in Settings (the developer name and password, then the player's account, optional), one lookup at a time. Never log the account password. A custom cover (063) always wins. Related: modules/cover.md.

## Decisions
- 2026-12-23: set blocked, because the service could not be tried without a developer access and the terms were not checked.
- 2026-12-24, read on screenscraper.fr/webapi2.php: every call needs a developer name, a developer password and a software name; the player's own account is separate and optional; the developer access is asked for on their forum. Read through a summary, to confirm there: only entirely free applications may use the API. Not found: the quotas, a credit to show, any rule for an open source app.
- Product Owner, 2026-12-24: the access is an option typed in the app's Settings, not built into the APK, so no developer password ships with the app or enters the repository. Built and tried against a fake server; the real service is for the Product Owner to check once they have an access.
