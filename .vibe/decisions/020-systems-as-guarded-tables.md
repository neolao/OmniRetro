---
date: 2026-12-07
status: accepted
---
# Systems as guarded tables
**Context:** Item 047 adds NES, SNES, Game Boy and Game Boy Color, the first systems beyond the GBA; seven later families will follow the same path.
**Decision:** A system stays a string id with one row per table (platform, core, BIOS catalog, name, touch pad, rewind estimate); JVM tests loop over the known systems and fail when one lacks a row or its game database asset. Defaults that follow from the kind of screen are derived from it (4:3 for a television system) instead of being listed per system.
**Reason:** The id is already stored on disk (save folders, settings keys, records, shared configs), so an enum would add a parse step to about 26 files for a guarantee a short test gives; the silent fallbacks found (a system shown by its folder name, GBA buttons on any system) are what the tests catch.
**Rejected alternatives:** A system enum with exhaustive `when` (compile-time completeness, but a parse and format step at every storage edge). Adding rows with no guard (each later family could forget one table silently).
