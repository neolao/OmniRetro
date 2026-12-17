---
date: 2026-12-17
status: accepted
---
# Disc sets: one game per .cue, .m3u or "(Disc N)" group
**Context:** Disc games (item 034) span several files: a .cue and its .bin tracks, several discs listed by an .m3u or named "(Disc 1)", "(Disc 2)"…; until now a game was one file with one key, one save name and one virtual file.
**Decision:** A pure disc-set model in `rom/` resolves, from a folder's file names and the text of its .cue/.m3u files, which files form one game and its name; the scan, the launch and the save name all use it. A set's key is its disc 1's key (a .cue's CRC is the CRC of the .cue file), its save is named after the set and takes over disc 1's save when it has none (save states of disc 1 are not carried over: no released build read disc images before; PO, 2026-12-17), and every file of the set is passed to the core as virtual files under one virtual folder, with an .m3u (the player's, or one written to the cache) when there are several discs. When an .m3u and "(Disc N)" names disagree, the .m3u decides.
**Reason:** Scan, launch and saves must agree on what "the game" is; one model keeps them from drifting, and keying on disc 1 keeps existing favorites, history and saves of "(Disc 1)" files.
**Rejected alternatives:** Launching every disc game through a synthesized .m3u, even a single .chd (changes the working .chd path for nothing); copying the set into the app cache and launching it by path (copies gigabytes per launch and drops read-in-place).
