---
date: 2026-12-05
status: accepted
---
# The Game Runs In Its Own Process

**Context:** A native crash of the libretro core kills its whole process; item 036 asks that OmniRetro stays usable and shows a crash screen naming the game.
**Decision:** GameActivity runs in a `:game` process that is ended when the game screen closes; the settings move from SharedPreferences to a small file store read on every access and written under a file lock (imported once from the old preferences), and the save lock adds a cross-process file lock to its in-process mutex.
**Reason:** Only a separate process keeps the library on screen after a native crash; SharedPreferences cache and rewrite their whole map per process, so both processes writing settings (display, touch layouts, save folder) would silently lose updates.
**Rejected alternatives:** One process with the crash shown at the next launch (simpler, but OmniRetro closes, against the item); a separate process keeping SharedPreferences (lost updates between processes); a ContentProvider for settings (more machinery than a locked file for a handful of keys).
