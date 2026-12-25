---
date: 2026-12-25
status: accepted
---
# A game ScreenScraper does not answer for is skipped for a day
**Context:** With the real service, the first game asked got no answer in 15 s, then in 60 s, while seven others were answered within seconds. The queue paused with that game still first, so no other game was ever asked.
**Decision:** No answer is a read timeout (30 s), an unreadable answer or an unexpected status. The game is then remembered for 24 hours on the device and the next one is asked. Three in a row pause the search until the player comes back to the app. No connection, or the API closed (401, 423), still pauses at once with the game first. This amends ADR 054, where an answer that cannot be read paused the search.
**Reason:** One game must not hide the service from the others; three in a row look like a service in trouble, which must not be asked for a whole library. A refusal takes the service 10 s, so 30 s leaves room.
**Limits:** When the whole service hangs, three games at each return to the app wait for a day. Why the service does not answer for some games is not known.
**Rejected alternatives:** Moving the game to the back of the queue (it is asked again at each return); a longer wait (60 s changed nothing).
