---
date: 2026-12-25
status: accepted
---
# What ScreenScraper refuses or does not have is remembered on the device
**Context:** The developer request form of ScreenScraper commits OmniRetro to respect the daily quotas and to avoid useless requests. A game without a cover was asked again after every restart, and a spent daily quota was tried again at each return to the app.
**Decision:** A game the service does not know, has no front cover for, or gives no usable image for is not asked again for 30 days. After HTTP 430 or 431, on a lookup or an image, no lookup is made with that login for 24 hours. Both survive a restart, in `filesDir/screenscraper-lookups.tsv`. HTTP 429 still pauses only until the player comes back to the app. An answer that cannot be read, or a network failure, is not remembered: it pauses the search until the player comes back. This amends ADR 052, where any quota paused only until then and an unknown game was asked again after a restart.
**Reason:** The API documentation gives the codes but not the hour the daily quota starts again: 24 hours always reach the next day. 30 days leave time for the service to gain a cover without asking often. The quota belongs to an account, so another login is not stopped.
**Limits:** The login is written in plain text in the private storage of the app, as in Settings, never a password. The player cannot ask again sooner, except by clearing the data of the app. The real service was not tried: only a fake server.
**Rejected alternatives:** Waiting for midnight on the phone (it may not be the midnight of the service); never asking again (a cover added later would never come); reading the quota numbers of each answer (more to handle for the same stop).
