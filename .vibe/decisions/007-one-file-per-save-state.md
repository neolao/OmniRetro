---
date: 2026-12-01
status: accepted
---
# One File Per Save State
**Context:** Save states (4 slots, a quick slot and the autosave per game) each carry a state, a screenshot and a date, and live in the Syncthing-synced save folder next to the save RAM.
**Decision:** Each state is one container file (`<game>.slot1..4.omstate`, `<game>.quick.omstate`, `<game>.auto.omstate`): versioned header, core id, taken-at time, hashes of the save RAM it goes with, PNG screenshot first, state bytes, SHA-256 footer; written and read through the save RAM's crash-safe write and recovery. Whether to resume the autosave is decided by comparing save RAM hashes, never device clocks.
**Reason:** The folder port renames one file at a time and Syncthing syncs files independently: separate state, picture and metadata files could not be kept consistent after a crash or during a sync, while one file inherits decisions 002 and 003 unchanged. Hashes stay right when device clocks disagree.
**Rejected alternatives:** Separate state, PNG and metadata files (a crash or a partial sync mixes versions); immutable content-named files plus a per-game manifest (one shared manifest turns every two-device save into a Syncthing conflict); RetroArch names (`.state1`, `.state.auto`), which the handheld's RetroArch would try to load.
