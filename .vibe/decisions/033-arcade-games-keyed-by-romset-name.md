---
date: 2026-12-14
status: accepted
---
# Arcade games keyed by romset name, per-game facts from the FBNeo list and the core

**Context:** Item 051 adds arcade games played by FinalBurn Neo. An arcade zip is the game itself (a romset), FBNeo identifies a game only by the zip name, and picture size, orientation and buttons vary per game rather than per system.

**Decision:** An arcade game's key is `arcade` plus the CRC32 of its lowercase romset name (the zip name without `.zip`), an exception to ADR 010's content key; the bundled arcade list, generated from FBNeo's arcade DAT, is keyed by the same CRC and gives the title, the parent romset, the Neo Geo BIOS need and the displayed picture size and orientation. A zip is Arcade when a folder above it is named `arcade` or `fbneo`, or when it holds no playable ROM of another system and its name is in the list. The buttons a game uses come from the core at run time (input descriptors), and a missing ROM is detected by an error-level core log during loading, since FBNeo reports a successful load and draws its own error screen.

**Reason:** FBNeo cannot run a renamed set, so the name is the game's identity; the zip's own CRC would change when a set is rebuilt or recompressed with no change to the game and needs the whole zip streamed at scan. The DAT has the picture size before loading (so a vertical game is laid out upright from the first frame) but no input data, which only the core declares.

**Rejected alternatives:** The CRC of the whole zip as the key (scan cost, lost records on a recompressed set, no title lookup in the DAT). A generated table of per-game buttons (no source carries it offline). Checking every ROM of a set against the DAT at launch (a much larger bundled list, for a cause the core already reports).
