---
date: 2026-12-25
status: accepted
---
# The player searches a cover by name and picks it
**Context:** The automatic search finds a game by its content, so it misses arcade games, most discs and changed files, and the player could not correct a wrong cover. ADR 052 rejected a search by name because a wrong cover is worse than none.
**Decision:** The game menu has a search by name on ScreenScraper, started by the player, who picks one of the covers shown. The pick is kept as a custom cover. The search is limited to the console of the game, except for arcade, which has no single id at the service. Every request of the app to ScreenScraper, images included, goes through one gate: one at a time, 1.2 s apart.
**Reason:** The player sees the cover before it is kept, so a wrong match does no harm; an automatic search by name stays rejected. The images are loaded one by one because the service counts simultaneous requests.
**Limits:** Up to 30 images load one after the other, so the last ones take a minute or more. Each search spends the quota of the day. The automatic search and the manual one wait for each other.
**Rejected alternatives:** Asking the same game again by content (does not help when the file is not recognised); handing the image addresses to the image loader of the app (it loads several at once and could log or cache an address, which can hold the passwords).
