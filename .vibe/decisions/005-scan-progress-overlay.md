---
date: 2026-11-30
status: accepted
---
# Scan progress is an overlay of the previous index
**Context:** Item 038 shows "Looking for games… N found" during every scan and lists games as they are found, while a vanished game leaves the list only when the scan ends.
**Decision:** The pure scan takes a required per-file callback, called for each file confirmed in this pass (read or unchanged); the library keeps this pass's entries under its lock and shows the previous index with them laid over it, publishing on every read file and every 50 unchanged ones; the index is still written, and vanished games removed, only at the end (decision 004 unchanged).
**Reason:** It is the only option that shows games one by one inside a single large folder without rewriting the scan, and the whole merge stays testable on the JVM.
**Rejected alternatives:** Returning a lazy sequence of scan events (every scan helper rewritten into a second style the code base does not use); one callback per finished folder (with one big ROM folder, nothing appears until the whole folder is done).
