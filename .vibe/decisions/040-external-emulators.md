---
date: 2026-12-19
status: accepted
---
# External emulators from one declarative table
**Context:** Item 014 lets a console's games open in an installed standalone emulator app instead of the built-in core.
**Decision:** A pure table in `external/` describes each known emulator once (its packages, activity, action, how the game's document link is passed, extra values, consoles), taken from ES-DE's Android launch rules; only emulators that accept the game's own document link are listed. The console's choice is stored per system in the settings; the library launch builds the intent from the table, grants read access to that link, and records the launch, without preparing, copying or saving anything.
**Reason:** One definition per emulator keeps intents out of the screens; passing the document link needs no file copy nor a file provider, and the external app keeps its own saves.
**Rejected alternatives:** Emulators that need a file path or a link from the frontend's own file provider: OmniRetro only holds document links from the ROM folders. Offering every installed app that opens the file type: the criteria ask for a known list.
