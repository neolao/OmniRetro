---
status: in_progress
---
# Respect ScreenScraper Daily Limits

## Description
The ScreenScraper developer request form commits OmniRetro to respect the daily quotas and the threads allowed, and to keep what it gets on the device to avoid useless requests. Today a game the service does not know is asked again after every restart of the app, and a spent daily quota is tried again at each return to the app.

## Acceptance Criteria
- [ ] A game ScreenScraper does not know, or has no front cover for, is not asked again for 30 days, even after a restart of the app.
- [ ] After a spent daily quota (HTTP 430) or too many unknown games in the day (HTTP 431), nothing is asked with that account for 24 hours, even after a restart, and Settings says so.
- [ ] When ScreenScraper asks to slow down (HTTP 429), the search pauses until the player comes back to the app, and Settings says so.
- [ ] Covers already found stay displayed, and the search goes on by itself once the wait is over.

## Notes
Product Owner, 2026-12-25: "Il faudra respecter ça" (the form of the developer request). Already respected: one request at a time, 1.2 s apart, covers kept on the device. The API documentation (https://www.screenscraper.fr/webapi2.php) gives the codes 429, 430 and 431 but not the hour at which the daily quota starts again, hence 24 hours. Related: ADR 052 and 053.
