---
status: done
---
# Custom Game Covers

## Description
Let the player choose their own cover image for a game, because the automatic covers (libretro thumbnails) are missing or wrong for some games. The chosen image replaces the automatic one wherever the cover shows.

## Acceptance Criteria
- [x] From a game's menu, the player can pick an image file and it becomes that game's cover on the Home, Systems and Search screens
- [x] The custom cover is kept after the app restarts and after a library rescan (it is tied to the game's content, as favorites are)
- [x] The player can remove the custom cover, and the automatic cover (or the initials placeholder) comes back
- [x] An unreadable or non-image file is refused with a message, and the previous cover is kept

## Notes
Open questions: where the image is stored (copied into app storage vs. a reference to the picked file); image size limits and resizing; whether the choice is reachable with a gamepad (ADR 022). Related: modules/cover.md, home/GameMenu.kt.
