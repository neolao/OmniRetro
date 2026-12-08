---
date: 2026-12-08
status: accepted
---
# App theme tokens, theme choice and one focus treatment
**Context:** Backlog 056 gives the menus the "Console" look chosen in `.ux/style.md`, a Light / Dark / Automatic setting and full gamepad navigation; until now every screen used Material 3 defaults in a forced dark theme, with literal colours in the game overlays.
**Decision:** The style lives once in `ui/`: light and dark palettes mapped onto the Material 3 colour scheme (plus focus, halo and status colours the scheme has no role for), the bundled Lexend type scale and the shapes; one shared focus modifier draws the ring on every focusable; screens use shared header, group and row components. The theme choice is a plain setting resolved in `MainActivity` (the launcher hosting the library screen) and `SetupActivity`; the game process always uses the dark palette. Game cards size from the window (150, 170 or 190 dp by width, shrunk to fit 60 % of the height, never below 96 dp), because a fixed 150 dp overflowed a landscape phone. A JVM test checks the contrast of every palette pair.
**Reason:** One source of values keeps light and dark consistent and lets a test guard contrast; Material 3 components then pick the colours up without per-screen work.
**Rejected alternatives:** Dynamic colour (Material You): changes the identity per phone and is absent below Android 12. A custom design system replacing Material 3 components: far more code for the same result. A window-size-class dependency for the navigation rail: one width check on the configuration is enough.

```mermaid
flowchart LR
  style[".ux/style.md"] -->|initial values| tokens["ui/ palette, type, shapes"]
  setting["Theme setting (Light/Dark/Automatic)"] --> resolve["resolved dark?"]
  system["phone dark mode"] --> resolve
  resolve --> theme["OmniRetroTheme"]
  tokens --> theme
  theme --> library["Library + Settings + Setup"]
  tokens -->|always dark| game["Game: pause panel, touch editor"]
  focus["shared focus modifier"] --> library
  focus --> game
```
The diagram shows where the style values came from and which screens they reach. Once implemented, `ui/Palette.kt` and `ui/OmniRetroTheme.kt` are the source of truth (including the `outline` token, at least 3:1, for field and outlined-button boundaries); `.ux/style.md` is the design intent and is updated in the same change.
