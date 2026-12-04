---
date: 2026-12-04
status: accepted
---
# Custom touch layouts as a table of controls over the computed default
**Context:** Item 009 lets the user move and resize each touch control per system and orientation, which turns the touch geometry into user data looked up by control (selection, saved values, hits).
**Decision:** The touch placement holds its controls as one table from control to shape instead of seven named fields; the screen split still computes the picture and the default controls. A saved layout is a full snapshot of every control (centre as a fraction of the area left by the insets, size as a factor of the nominal size), applied by a pure function that keeps each drawn control inside that area, encoded by a pure versioned codec in the settings preferences per system and orientation; the opacity is one global value. Every control under a finger is pressed.
**Reason:** One table means one list of controls for hits, drawing, descriptions, editing and storage, and hiding or adding controls (item 029) becomes a row less or more. Fractions and factors keep a layout valid across window sizes; a full snapshot keeps controls the user placed from moving when the default changes.
**Rejected alternatives:** A sparse overlay of tweaks on the seven named fields (the control list written five times, only one place checked by the compiler); storing absolute dp positions (wrong on another screen size or after the controls' scale changes); letting the picture grow into the room the moved controls leave (the Product Owner chose a fixed picture).
