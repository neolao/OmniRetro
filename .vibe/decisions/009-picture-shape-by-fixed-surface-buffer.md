---
date: 2026-12-02
status: accepted
---
# Picture aspect and integer scaling through the view size and a fixed surface buffer
**Context:** Item 026 lets the user pick the picture's aspect ratio (Original, 4:3, 16:9, Stretch) and an integer scaling per system, next to the filter and HD mode of the per-system display settings (decision 008), while LibretroDroid always keeps the core's aspect inside its viewport and does not expose the core's geometry.
**Decision:** A pure function computes the picture rectangle in screen pixels from the slot the touch controls leave, the game's native size written in the system table, the aspect, the integer switch and the orientation; the game view is laid out at that rectangle and its surface buffer is fixed to the core's aspect, one to one with the view on the integer axis, so the screen compositor stretches the other axis.
**Reason:** It is the only way to show a non-native aspect with the library as it is, it keeps whole pixels on the axis the user asked for, and the shaders keep reading a buffer of the core's shape.
**Rejected alternatives:** The viewport alone (the library letterboxes to the core's aspect inside it); scaling the view with a transform (unreliable on a SurfaceView at API 23, the app's minimum); reading the geometry from the core (not exposed by LibretroDroid 0.14.0).
