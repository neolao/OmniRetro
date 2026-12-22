---
date: 2026-12-22
status: accepted
---
# Own folder browser as a documents provider
**Context:** Android TV (item 019) needs the ROM, save, BIOS and config folders to be chosen with a remote, but a Google TV has no system folder picker: Android 16 answers the folder request with a stub that does nothing.
**Decision:** When the system folder picker is missing or is that stub, OmniRetro shows its own folder browser. The chosen folder is served by a documents provider of the app over plain directories, so it is stored as a document tree link like every other folder. The app declares the storage permissions and asks for them only when its own browser is needed. A folder whose access was withdrawn is unavailable, never replaced by app storage.
**Reason:** The folder adapters of ADR 002, the disc files read in place (ADR 036) and the links given to external emulators (ADR 040) keep working on one stored form. ADR 040 rejected a link from our own provider because the app only held document links; here the link is still a document link.
**Rejected alternatives:** Storing plain paths next to document links behind one sealed type: safer to test, but external emulators would then need a second mechanism, a file provider. Path checks at each place that reads a stored folder: about seven places to keep aligned by hand. A message only: the app would be useless on these TVs.
