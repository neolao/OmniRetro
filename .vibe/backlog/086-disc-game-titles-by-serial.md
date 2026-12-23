---
status: todo
depends_on: [034]
---
# Disc Game Titles By Serial

## Description
Disc games (PlayStation, Sega CD, PC Engine CD, PSP) are listed by their file name, because the game database identifies games by CRC only. Read each disc's serial (for example SLES-00563) from the disc header and look it up in a serial database, so a badly named file still shows its real title and cover.

## Acceptance Criteria
- [ ] A PlayStation, Sega CD, PC Engine CD or PSP disc game whose serial is in the database shows its database title in the library, whatever its file name
- [ ] A disc whose serial is unknown or unreadable keeps its file name as title
- [ ] Reading the serial reads only the header bytes it needs, not the whole disc

## Notes
Split out of item 034 by the PO on 2026-12-17. Lemuroid lesson 016: header-only serial read. For a multi-disc set, disc 1's serial names the set.
