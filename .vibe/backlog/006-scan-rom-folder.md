---
status: in_progress
depends_on: [002]
---
# Scan ROM Folders Into A Library

## Description
Instead of picking a file each time, the user chooses one or more ROM folders and OmniRetro indexes the games they contain, recognizing each game and its system.

## Acceptance Criteria
- [ ] User can add a ROM folder; its games, including zipped ROMs, appear in the library with their title and system
- [ ] Games are identified through the libretro database (CRC or serial), and an unknown file is listed by its file name under the system its extension implies
- [ ] A rescan picks up added and removed files, and reads each unchanged or unknown file at most once
- [ ] A file that cannot be read is skipped and the scan finishes

## Notes
Lessons from Lemuroid items 006 and 016 (no double CRC pass, batched database queries, header-only serial read for PBP).
