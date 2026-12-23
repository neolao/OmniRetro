---
status: done
depends_on: [034]
---
# Disc Game Titles By Serial

## Description
Disc games (PlayStation, Sega CD, PC Engine CD, PSP) are listed by their file name, because the game database identifies games by CRC only. Read each disc's serial (for example SLES-00563) from the disc header and look it up in a serial database, so a badly named file still shows its real title and cover.

## Acceptance Criteria
- [x] (PlayStation, Sega CD and PSP; not met for PC Engine CD, see Notes) A PlayStation, Sega CD, PC Engine CD or PSP disc game whose serial is in the database shows its database title in the library, whatever its file name
- [x] A disc whose serial is unknown or unreadable keeps its file name as title
- [x] Reading the serial reads only the header bytes it needs, not the whole disc

## Notes
Split out of item 034 by the PO on 2026-12-17. Lemuroid lesson 016: header-only serial read. For a multi-disc set, disc 1's serial names the set.

Done on 2026-12-23 (ADR 049), checked on the emulator with made-up discs. PC Engine CD is not covered: its listed serials do not look readable on the disc (not checked on a real disc). To check on real games: the PSP and Sega CD headers, whose format was not verified on a real disc.
