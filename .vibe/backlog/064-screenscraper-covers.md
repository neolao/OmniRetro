---
status: todo
---
# ScreenScraper Covers

## Description
Fetch game covers from ScreenScraper, in addition to libretro thumbnails, so that more games get a cover, matched by the game's content rather than only by its file name.

## Acceptance Criteria
- [ ] The player can turn ScreenScraper on in Settings and enter the ScreenScraper access there: the developer id and password every call needs, and their own account, optional
- [ ] A game with no libretro cover gets its cover from ScreenScraper, found by its content (CRC), and shows it on the library screens
- [ ] When ScreenScraper is unreachable, over its quota or refuses the account, the app shows a clear message in Settings and the library keeps working with the covers it already has
- [ ] A cover found is kept on the device, so the game is not asked for again until the player clears covers

## Notes
Open questions: ScreenScraper API terms (developer registration, rate and daily quotas, credit to show in the app); whether it also fills game names and other data; order of sources (libretro first or ScreenScraper first); how it combines with 063 (a custom cover always wins). Never log the account password. Related: modules/cover.md.

## Blocked
2026-12-23: needs decisions and credentials only the Product Owner can give, and the service cannot be tried without them.
- ScreenScraper's API is believed to require a registered software (a developer id and password, plus the software name) on top of the player's own account; the terms, the daily quotas and the credit to show were not checked (non vérifié, no network access to the service from this run). The Product Owner has to register OmniRetro there and say where the developer keys live (a build secret, as the signing key is).
- Open questions to settle first, from the notes above: source order (libretro first or ScreenScraper first), whether names are filled too, and the quota the app must respect.
- Once the keys exist: `/vibe:feature 064` puts it back in play. A custom cover (063) always wins over a fetched one.
- 2026-12-24, read on screenscraper.fr/webapi2.php: every call needs a developer id, a developer password and a software name; the player's own account is separate and optional per call, though the service may close to anonymous players. The developer access is asked for on their forum (frub=12). Read through a summary, to confirm there: only entirely free applications may use the API. Not found: the quotas, a credit to show, any rule for an open source app, whose APK lets anyone extract the developer password.
- Product Owner decision, 2026-12-24: the access is an option typed in the app's Settings, not built into the APK. No developer password ships with the app or enters the repository, so the item can be built and tried against a fake server; the real service is checked by the Product Owner once they have an access.
