---
date: 2026-12-11
status: accepted
---
# Gamepad mapping per console and per pad model

**Context:** Backlog item 062 lets the player choose which physical gamepad button drives each console button and each shortcut (Pause, fast forward, rewind, DS screen). Before it, the game buttons were fixed and the three shortcuts were global settings limited to L2, R2 or none.

**Decision:** One mapping per console and per pad model (the `InputDevice` name), holding the console's game buttons and its shortcuts together. A pad model never edited uses the default mapping, computed from the legacy global shortcut settings exactly as the game resolved them before (a shortcut on a button the console's pad uses is dropped; rewind, when on, takes a button it shares with fast forward). The first edit stores the whole effective table of that console and pad, so later changes to rewind on/off or to the default never move a button the player has set. One physical input serves one role at most: assigning a taken input asks to swap or cancel; Pause always keeps an input; fast forward, rewind and DS screen may be none. Pause becomes a shortcut, on Back by default, and Back may be given to a game button; the Android Back gesture still opens the pause panel. The pure rules live in a new `gamepad/` package (mapping, defaults, assignment, codec, and a closed `Route` the game screen matches exhaustively on each input); the store is one settings key per console holding every pad model; the legacy keys are read, never written again. The D-pad and the sticks are not remapped. The mapping stays in the local settings file and is not carried by the config folder (ADR 015: gamepad settings are device settings).

**Reason:** The physical layout differs between pads and between consoles, and the PO wants each console's own button names; storing whole tables after the first edit keeps the player's choice stable; a closed route type gives every "what does this input do" rule one JVM-tested home instead of scattered checks in the activity.

**Rejected alternatives:** One mapping for every console (button names would not match the console's); keeping the shortcut-button checks in the activity and only translating game keys (rules untestable, three edits per new shortcut); rewriting events into canonical key codes before the existing code (shortcuts have no canonical key code, it would need invented ones); storing only the differences from the default (a change of default or of rewind on/off would silently move or free a button the player set).
