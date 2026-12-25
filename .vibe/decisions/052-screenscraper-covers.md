---
date: 2026-12-24
status: superseded by 053 (developer access only)
---
# ScreenScraper as a second source of covers, with the player's own access
**Context:** Some games have no cover in libretro-thumbnails, which are found by title. ScreenScraper finds a game by its content, but each call needs a developer name and password.
**Decision:** ScreenScraper is asked only for a game whose libretro cover does not exist, one game at a time, at least 1.2 seconds apart. The player types the developer name and password, and optionally their account, in Settings; nothing is built into the app. A cover found is kept as a file of the device, like a custom cover but in its own folder, until the player deletes them; a custom cover always wins. A quota or a network failure (and a 401, the API closed to non-members) pauses the queue until the player comes back to the app; a refused access (403, 426) until it is changed. The lookup follows no redirect, so the passwords go nowhere else.
**Reason:** An APK of an open source app cannot keep a password secret. Asking libretro first spares the quota.
**Limits:** The access is stored in plain text in the private storage of the app, which is left out of Android's backups. Arcade games are not asked: their key comes from the file name (ADR 033). A disc game is asked with the CRC of the file listed, which rarely identifies a `.cue` or a `.chd`. A game the service does not know is asked again after the app restarts. The real service was not tried: only a fake server.
**Rejected alternatives:** Keys built into the APK (extractable by anyone); ScreenScraper first (spends the quota on covers libretro already gives); search by name (a wrong cover is worse than none); its titles and texts (not asked for).
