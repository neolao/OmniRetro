---
date: 2026-12-06
status: accepted
---
# Touch editor drag from the finger position
**Context:** Snapping in the touch controls editor needs the unsnapped position the finger asks for, or a snapped control sticks to its guide, since each small move would snap it again.
**Decision:** The editor screen passes the absolute centre the finger asks for (centre at touch-down plus the distance travelled) on every move; the editor snaps it, clamps it to the area and out of the panel, and keeps only the guides it holds, never a drag in progress.
**Reason:** Release past the snap distance works by construction and no gesture state can go stale after a cancelled gesture; the gesture already counts the distance travelled.
**Rejected alternatives:** The editor keeping the drag in progress (start, move, end in order, stale after a cancelled gesture); snap targets as a set of rule objects (two fixed target sources, no such pattern in the touch model).
