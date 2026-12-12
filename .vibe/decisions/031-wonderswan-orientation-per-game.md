---
date: 2026-12-12
status: accepted
---
# WonderSwan orientation per game

**Context:** Item 050 adds the WonderSwan and WonderSwan Color on mednafen_wswan. Some games are played with the console held vertically: the core then rotates the picture (`wswan_rotate_display`) and reads its pads differently (`wswan_rotate_keymap`), but it does not read the cartridge's vertical flag, so the orientation has to come from the app.

**Decision:** A per-game app setting "Console held" (Horizontally by default, Vertically), stored with the game's display overrides and shown in the game options for WonderSwan games only. One pure resolved value turns it into the core options (both `wswan_rotate_*` keys, app-owned and hidden from the core option lists, as the Nintendo DS layout keys of ADR 024), the picture size (width and height swapped when vertical) and a touch pad id (`ws`, `wsc`, or `<system>_vertical`), which selects the touch controls, their labels and their stored layouts and profiles. Save folders, records, settings and the gamepad mapping keep the real system id; the gamepad mapping holds the union of both pads' buttons, the core's keymap giving each its meaning, and the Gamepad screen shows both names of each button. The phone's orientation keeps following the game screen orientation setting.

**Reason:** The app must know the geometry and the controls it asked the core for (ADR 024, ADR 009); a pad id puts the variation on the only thing that changes (the set of controls and its layouts) without splitting the game's identity.

**Rejected alternatives:** Exposing `wswan_rotate_display` as a normal per-game core option (its "manual" value and the editable keymap give a rotation the app cannot know, and it shows the core's wording); a second system id for vertical games (one game would get two save folders, two favorites and history entries); asking at the first launch of each game (the PO chose Horizontal by default with the choice in the game options).
