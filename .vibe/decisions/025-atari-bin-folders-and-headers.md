---
date: 2026-12-09
status: accepted
---
# Atari: .bin by folder, headers left out of the content CRC
**Context:** Adding Atari 2600 (Stella), 7800 (ProSystem) and Lynx (Handy), item 049. Their dumps also come as `.bin`, and many 7800 and Lynx files carry a header (128 bytes `.a78`, 64 bytes `.lnx` starting with "LYNX") that the No-Intro database leaves out.
**Decision:** The ADR 021 folder hint now places a `.bin` under Mega Drive, Atari 2600 or Atari 7800 from the folder names, one table of normalised names per system; any other `.bin` stays refused. The content CRC skips a 7800 or Lynx header when the bytes show one, like the SNES copier header, so headered and headerless dumps get the same name and cover.
**Reason:** The extension alone cannot tell three consoles' `.bin` apart, and the database only knows headerless content.
**Rejected alternatives:** guessing a `.bin` system from its size (2600 and 7800 sizes overlap); keeping headered CRCs (most licensed games would show under their file name with no cover).
