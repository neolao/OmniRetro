---
status: todo
---
# Game Name In Pause Menu

## Description
The pause menu title shows the game's file name without its extension ("gridlee", "sf2ceua" for arcade games) instead of the name the library shows ("Gridlee", "Street Fighter II': Champion Edition (USA 920313)"). Show the library name, so the player recognises the game, on every console.

## Acceptance Criteria
- [ ] A game launched from the library shows its library name as the pause menu title (an arcade game shows its FBNeo title, a console game its database title or its file name when the database does not know it)
- [ ] A game opened from the phone's files keeps its file name as the pause menu title
- [ ] The in-game save and the save states keep their current file names (`<game>.srm`, as RetroArch expects), so existing saves are still found

## Notes
Raised by the PO after item 051 (2026-12-14). Today the launch passes `gameName(displayName)` to the game screen, and that name also names the save files: the title shown and the save name must be separated.
