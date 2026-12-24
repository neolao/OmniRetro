---
date: 2026-12-24
status: accepted
---
# A console can offer a second built-in core
**Context:** Each console had one core. The Product Owner wants to choose, starting with Game Boy and Game Boy Color: mGBA, already bundled for the Game Boy Advance, beside Gambatte.
**Decision:** A table lists the consoles with several cores, the default first; the platform table keeps the default. The choice is per console, on the device, and sits in the console's **Emulator** row beside the external apps (ADR 040). Everything that names the core of a console asks for the chosen one: launch, core options, states, shared configs. The in-game save is shared by the cores of a console; a save state stays with the core that wrote it, and the lists, the overwrite question and the resume message name that core. For Game Boy, the app turns off the Super Game Boy border of mGBA, which would change the size of the picture.
**Reason:** One place for "what runs this console" is clearer than two settings. A trial with a program that counts its launches in its save went from Gambatte to mGBA and back without losing the count, on both consoles.
**Limits:** Resuming where the game was left does not work across a change of core: the game starts from its in-game save, and leaving replaces the former automatic state. The clock of a cartridge is not saved, with either core.
**Rejected alternatives:** A choice per game (more to build and to explain, not asked for); deleting or converting the states of the other core (they work again when the player goes back); a separate setting beside the Emulator row (two choices that contradict each other when an external app is picked).
