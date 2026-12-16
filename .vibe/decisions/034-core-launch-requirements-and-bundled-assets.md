---
date: 2026-12-16
status: accepted
---
# Core launch requirements and bundled core assets
**Context:** Nintendo 64 and PSP bring the first cores that need OpenGL ES 3 (hardware rendering), and PPSSPP needs its own asset files extracted from an archive bundled in the APK.
**Decision:** A pure table in `bios/` lists, per core, its launch requirements (OpenGL ES 3, bundled assets with archive, folder, version and unpacked size). One check runs in `MainActivity.open()` after the ROM is resolved, for library and picker launches alike, and maps a failure to a typed launch failure. The assets are extracted once into the core system directory through a scratch folder, every entry's canonical path checked inside it, renamed into place, with a version marker written last; a missing or stale marker means delete and extract again.
**Reason:** One place covers both launch paths and the next core with the same needs adds one table row; the gate and the extractor stay pure and JVM-tested, like the Sega CD BIOS gate.
**Rejected alternatives:** Two more private checks in `MainActivity.prepareGame` (the picker path stays unchecked, the per-system chain grows); extraction in the game process during loading (the game screen only has a generic error screen, and it splits launch failures across two processes).
