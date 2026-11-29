---
status: in_progress
depends_on: [002]
---
# Persist In-Game Save RAM

## Description
In-game saves (battery save, `.srm`) must survive closing the game. Lemuroid swallowed save I/O errors, so a failed read looked like "no save" and the next write overwrote the real file; OmniRetro must never do that.

## Acceptance Criteria
- [ ] After saving in game and closing it, reopening the game restores the in-game save
- [ ] A missing save file starts the game fresh with no error
- [ ] When an existing save file cannot be read, the user sees an error naming the game and that file is not overwritten during the session
- [ ] When writing the save fails, the user sees an error naming the game, and a partial write never replaces the previous file

## Notes
Lesson from Lemuroid item 002. Write through a temporary file then rename, so a crash mid-write keeps the old save. Saves go to an app-private folder here; item 004 makes the folder user-chosen.
