---
date: 2026-12-25
status: accepted
---
# The player decides when ScreenScraper is asked
**Context:** Covers were asked when a game without one showed on screen, with an on/off switch only. The Product Owner could neither control nor adjust it.
**Decision:** The switch becomes a choice: off (the default), on demand (only a search the player starts), automatic (as before). The older switch is read when the choice was never made: on gives automatic. A search of all missing covers, started from Settings, goes through the library one game at a time in the process of the app, with the same rules as the automatic one (gate, memory, three games without an answer). A game is asked only when nothing gives it a cover; whether libretro has one is checked first with a HEAD request to GitHub.
**Reason:** The quota of the day belongs to the player, who decides where it goes. Asking libretro first spares it.
**Limits:** Android can end the app in the background, and the search with it; started again, it skips what is kept or remembered. The libretro checks are done again for the games that have a libretro cover. Three failed checks in a row end the search as unreachable.
**Rejected alternatives:** A background job that survives the app (a notification and a permission for something done once in a while); trusting the covers seen on screen only (most games were never shown).
