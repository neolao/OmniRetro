---
status: in_progress
depends_on: [005, 007]
---
# Manage Games, Folders And States

## Description
The user manages their library and progress: a menu per game, the ROM folders, and the save states.

## Acceptance Criteria
- [ ] A long press on a game opens its menu: play, add to or remove from favorites, create a home shortcut, reset its settings to the system defaults
- [ ] The user sees the list of ROM folders, removes one (its games leave the library, the files are not deleted) and rescans them
- [ ] The user sees a game's save states with their screenshot and date, and deletes one after confirming
- [ ] The in-game save file (`.srm`) is never deleted by these actions

## Notes
Item 016 (home shortcuts) and item 027 (config export) hang their actions on this game menu.
