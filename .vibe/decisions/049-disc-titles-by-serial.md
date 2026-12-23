---
date: 2026-12-23
status: accepted
---
# Disc games titled by the serial read in the disc
**Context:** The game databases find a title by the CRC of the file, which a disc image does not have (several files, or a compressed `.chd`): disc games showed their file name.
**Decision:** The library scan reads the serial in the disc itself (PlayStation: the boot line of `SYSTEM.CNF`; PSP: `UMD_DATA.BIN`; Sega CD: the product number of the header) and keeps it in the index; the title comes from lists made from the Redump dats of libretro-database. Only a few sectors are read, from a `.bin` through its `.cue`, an `.iso` or a `.chd` version 5; the readers (ISO 9660, CHD map, LZMA) are our own small pure code in `rom/`, bounded against a damaged file, which then keeps its file name. A serial that several games or regions share is not in the lists: a wrong title is worse than a file name. The title never changes the key, the save name or the states of a game. The box art of a game on several discs is looked for under its first disc, as libretro names it.
**Reason:** Right titles and covers whatever the file name, without reading gigabytes nor adding a dependency.
**Limits:** `.pbp`, `.cso` and zipped discs, and `.chd` hunks compressed with zstd or FLAC, keep their file name. PC Engine CD is left out: its listed serials look like catalogue numbers that the disc is not known to hold (not checked on a real disc). A `.bin` replaced by another game while its `.cue` stays unchanged keeps the title read first. The index version changes, so the ROM folders are read again once.
**Rejected alternatives:** A CHD or LZMA library (a dependency or native code for four sectors); hashing the first track (reads the whole disc, and a `.chd` would have to be unpacked); asking an online service by file name (needs an account, and the file name is what cannot be trusted).
