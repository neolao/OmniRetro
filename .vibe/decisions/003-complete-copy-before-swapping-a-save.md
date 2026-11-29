---
date: 2026-11-29
status: accepted
---
# A complete copy is marked before a save is swapped
**Context:** Decision 002 swaps a save through a backup; its scratch files start with `.syncthing.`, and Syncthing deletes such files once they are more than 24 hours old, while a renamed backup keeps the old save's date.
**Decision:** The temp file is renamed to a "complete" scratch name once it is fully written and synced; only then is the old save moved to the backup and the complete copy renamed to the save. After a crash, the next read promotes the complete copy first, the backup second, and only deletes a temp file that was never marked complete.
**Reason:** The complete copy has a fresh date, so Syncthing's cleanup cannot remove the newest save between the crash and the next game start unless the game stays closed for more than 24 hours.
**Rejected alternatives:** Scratch names Syncthing syncs (scratch files would reach the handheld and deletions would travel); copying the old save into a fresh backup (still no way to tell a complete temp file from a partial one).
