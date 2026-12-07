---
date: 2026-12-07
status: accepted
---
# BIOS found by the library scan and copied next to the core
**Context:** Item 022 lets the player choose a BIOS folder; BIOS files are recognized by checksum in that folder and in the ROM folders, and the GBA core (mGBA) opens `gba_bios.bin` by path from its system directory.
**Decision:** The library scan also reads ROM-folder files whose size or name matches a catalog BIOS (the name match lets a same-name file of another content show as a wrong version), so BIOS found there are a projection of the library index; the BIOS folder has its own small pass. After each pass, the found BIOS are copied (temp file then rename) into the app's system directory under their libretro name, and only catalog names are ever deleted there.
**Reason:** The ROM-folder failure rules (a failed listing never means the files are gone, unchanged files are not re-read) already live and are tested in the library scan; reusing them avoids a second listing per launch and a duplicated rule whose mistake would delete a BIOS. A copy is needed because the core takes a file path, not a stream.
**Rejected alternatives:** A separate BIOS scan of every folder at launch (second SAF listing, duplicated failure rules). Copying the BIOS at game launch (three launch sites, a new launch failure mode). Reading in place without a copy (the core cannot read a folder picked with the system picker).
