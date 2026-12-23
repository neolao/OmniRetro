---
date: 2026-12-23
status: accepted
---
# PC Engine CD: its own system, on a patched PC Engine core
**Context:** The bundled Mednafen PCE Fast core already reads PC Engine CD images, but it offers no disk control (neither the bundled build nor the latest source, both commit `2e08e70`): a game on several discs, listed once (ADR 036), would have had no way to reach its disc 2.
**Decision:** PC Engine CD is a system of its own (`pcecd`), placed by the folder name like PlayStation and Sega CD, with the pad and labels of the PC Engine. Its core gets a small patch that adds the libretro disk control over the discs of the `.m3u`, and we build it from the same commit (`tools/cores/`), as for Genesis Plus GX (ADR 046): the save states players have still load. The Super System Card 3 (`syscard3.pce`) is required, and checked before the launch by the gate Sega CD already had, now common to both. The core option that picks another card is hidden, since the app looks for no other card.
**Reason:** One disc behaviour for every disc console, and a missing BIOS explained before the game starts.
**Limit:** Games that only run with the Games Express card do not start.
**Rejected alternatives:** Listing each disc of a set as its own game on this console (against ADR 036, and an exception in the scan, the launch and the save names); discs under the `pce` system (its games start without a BIOS, and Syncthing folders of handhelds keep the two apart); requiring any of the four cards (System Card 3 also runs the games made for the earlier ones).
