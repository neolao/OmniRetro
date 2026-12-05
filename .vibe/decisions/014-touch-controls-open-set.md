---
date: 2026-12-05
status: accepted
---
# Touch Controls Become An Open Set: Hidden Defaults And Added Buttons

**Context:** Item 029 lets the player hide buttons of the default layout and add combination buttons and action buttons (quick save, quick load, fast forward, rewind, menu); ADR 011 made the layout a table of controls to prepare this.
**Decision:** A control is identified by a value that is either one of the default buttons or an added button with its own id (a combination of game buttons, or an action); the saved layout (codec v2, still reading v1) holds the spots of the visible default buttons, the set of hidden default buttons and the list of added buttons with their spots; hits on a combination press all its buttons, hits on an action raise that action (rewind while held, the others once per press).
**Reason:** Keeping one table for drawing, hits, editing and storage (ADR 011) means a hidden button is a missing row and an added button an extra row, with no second list to keep in step.
**Rejected alternatives:** A fixed enum with more entries and on/off flags (combinations are open-ended); action buttons outside the touch table (a second hit test and a second editor path).
