---
date: 2026-12-02
status: accepted
---
# Display settings per system, redrawn while paused without advancing the game
**Context:** Item 011 adds a picture filter and an HD mode, edited both in Settings and in the pause panel, with the frozen picture redrawn at once.
**Decision:** A pure value (filter, HD mode, HD quality, default written once, stored as stable string ids per system) and a pure rule mapping it, with the system's screen kind and the device's HD capability, to one shader; only the game screen knows LibretroDroid's shader types. While paused, a change sets the shader, then the state is serialized, one frame is drawn, and the state is restored, because every LibretroDroid draw also runs the core.
**Reason:** Two screens share one stored value through the existing settings store; the rule stays testable on the JVM; the snapshot keeps the paused game exactly where it was.
**Rejected alternatives:** Layered per-game overrides now (item 023 adds them on top later); a settings port with one adapter (no second store until item 028); redrawing without a snapshot (the game would advance one frame per change).
