---
date: 2026-12-04
status: accepted
---
# State deletion goes through the save protocol and only accepts state names
**Context:** Item 035 lets the player delete a game's save states from the library, the first deletion of a user file in the app (only scratch files were deleted before), in a save folder that Syncthing may share.
**Decision:** Listing and deleting a game's states are pure functions in `state/`; the delete goes through one `save/` function that first runs the crash-safe recovery for that name, then deletes the file, and refuses any name that is not a state name, so the in-game save (`.srm`) can never be targeted. The library reaches them from `MainActivity` on the IO dispatcher under the save lock, and the home screens only receive rows and callbacks.
**Reason:** A plain delete would let a leftover `.syncthing.*` backup or new file be renamed back to the state on the next read; restricting the delete to state names makes the `.srm` protection structural and testable on the JVM.
**Rejected alternatives:** Reusing the in-game `GameStates` session (needs a running core's id and couples the library to the game screen); a dedicated state-reference type only `state/` can create (no stronger than the state-kind parameter plus the name check in a single-module app).
