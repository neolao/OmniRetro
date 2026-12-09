---
date: 2026-12-08
status: superseded by 026 (screen layout value only)
---
# Nintendo DS screen layout owned by the app
**Context:** Item 033 lets the player choose the DS screen layout (Automatic, Stacked, Side by side, One large screen, plus Swap screens) per console and per game, touch the lower screen, and switch screens in one-screen mode. ADR 023 had pinned melonDS DS to top-bottom.
**Decision:** The layout is an app setting (a DS screens field in the system display settings and the game display overrides), resolved with the orientation and the screen shown into one pure `DsView` value; that value alone gives the core layout options (pushed live, the layout keys stay hidden and app-owned), the native picture size used for the picture and the fixed surface buffer (ADR 009), and the lower-screen touch area. Touches on that area are forwarded to the core through the game view, also when the touch controls overlay is shown. For the DS the native size now comes from that value instead of the system table row, a refinement of ADR 009. This supersedes the screen-layout part of ADR 023; its core, rewind and firmware decisions stand.
**Reason:** The picture size, the core geometry and the touch area must always agree; LibretroDroid exposes no geometry, so the app must know the layout it asked for. A spike showed melonDS DS applies a layout change live and LibretroDroid maps view touches into the drawn picture.
**Rejected alternatives:** DS fields branched on at each call site (the same decision written three times); cycling the core's Next Layout button (the app cannot know the resulting geometry, and its binding is unknown); exposing the core's ~17 layouts (user chose four simple ones).
