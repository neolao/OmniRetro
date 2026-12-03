---
status: in_progress
depends_on: [006]
---
# Browse The Game Library

## Description
The user finds and launches games from the library: a home screen with recent games, a list per system, favorites and search.

## Acceptance Criteria
- [ ] Home shows the recently played games, and tapping one launches it
- [ ] User can browse games by system, mark a game as favorite and see it in a favorites list
- [ ] Search by title returns the matching games as the user types
- [ ] Each game shows its cover when one is found, fetched over HTTPS, and a placeholder otherwise

## Notes
Cover source as in Lemuroid (libretro thumbnails), but HTTPS only (Lemuroid lesson 008).
