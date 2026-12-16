---
date: 2026-12-16
status: accepted
---
# Touch sticks capture their finger
**Context:** Nintendo 64, PSP and PlayStation (DualShock) touch controls gain analog sticks; ADR 006 kept the touch hit test stateless and rejected a per-finger capture state machine.
**Decision:** Only stick fingers are captured: a pure reducer `nextSticks(placement, fingers, holds)` claims a finger that goes down inside a stick circle, keeps its landing point as the stick centre until the finger lifts (even outside the circle), and gives the stick value as the offset over the radius, clamped to 1; claimed fingers are removed before the button hit test, and the holds live as Compose state beside the pressed buttons. Buttons, the D-pad and the crosses stay stateless as in ADR 006.
**Reason:** A stick that drops when the thumb slides past its edge is unplayable; the reducer follows the existing `nextActions` idiom, stays JVM-tested, and redraws the knob through Compose state.
**Rejected alternatives:** A mutable tracker copied from the DS `StylusTracker` (its fields are not Compose state, so the knob would not redraw, and it needs its own cancel); a finger-ownership state machine for every control (rewrites the working stylus code and goes against ADR 006 beyond the sticks).
