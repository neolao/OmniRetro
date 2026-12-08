---
status: adopted
mode: propose
date: 2026-12-08
decision: 001
previews: .ux/prototypes/style-console.html (https://claude.ai/artifact/EEafwWZfSCCoWRQvYgYqVR)
---

# Look and feel — OmniRetro

> Written by `/ux:style`. This is the visual reference for `/ux:design`, `/ux:prototype`, `/ux:implement` and the review agents. The values shown in the previews were the starting point; once implemented, the code tokens win (see Source of truth).

## Intent

OmniRetro should feel like the home screen of a modern console: the game covers do the talking, and what the gamepad has selected is always obvious. **Bold · cover-forward · calm.**
**Not this:** a stock Material settings app (no identity, weak focus), a neon/CRT pastiche (glare, poor legibility, competes with the game picture), glassy blurred surfaces (contrast varies under covers).

## Palette

Light and dark both exist; the setting is Light / Dark / Automatic (Automatic follows the phone, default). The pause panel and the touch controls editor always use the **Dark** column, over the game picture on the scrim.

| Token | Light | Dark | Usage | Contrast (on its usual background) |
|---|---|---|---|---|
| color.background | #F6F5FB | #0F0E17 | page behind lists and grids | — |
| color.surface | #FFFFFF | #1A1927 | rows, groups, cards, dialogs | — |
| color.surface-high | #ECEAF6 | #25243A | navigation bar/rail, raised panels | — |
| color.text | #1C1B2A | #ECEAF7 | body text, titles | 16.9:1 / 14.6:1 on surface |
| color.text-muted | #5A5873 | #A9A6C4 | descriptions, captions, counts | 6.8:1 / 7.4:1 on surface |
| color.border | #C9C6DC | #4A4868 | dividers and 1 dp cover frames — decorative only, never the only boundary of a control | 1.7:1 / 2.0:1 on surface (decorative, no 3:1 requirement) |
| color.outline | #7C7898 | #8A88AE | outline of fields and outlined buttons (their only boundary) | 4.2:1 / 5.1:1 on surface, ≥ 3.5:1 on every surface |
| color.primary | #5B2FD6 | #B9A4FF | the one primary action, active switch | 6.9:1 / 9.0:1 on background |
| color.on-primary | #FFFFFF | #1B0B4D | text on primary | 7.4:1 / 8.2:1 |
| color.primary-container | #E6DEFF | #3A2A78 | selected state (tab, segment), tonal buttons | — |
| color.on-primary-container | #24115F | #E6DEFF | text on primary-container | 12.3:1 / 9.1:1 |
| color.focus | #1C1B2A | #FFFFFF | focus ring | 16.9:1 / 17.3:1 on surface |
| color.focus-halo | #FFFFFF | #0F0E17 | 4 dp halo outside the ring so it holds on covers | — |
| color.error | #B3261E | #F2B8B5 | destructive actions, errors (always with an icon or text) | 6.5:1 / 10.1:1 on surface |
| color.on-error | #FFFFFF | #601410 | text on error fills | 6.5:1 / 7.7:1 on error |
| color.success / warning / info | #1B6E3A / #8A5A00 / #1F5FA8 | #7DD99A / #F5C451 / #9CC5FF | status lines (BIOS found, update) with an icon | 6.3 / 5.9 / 6.4:1 light, 10.1 / 10.6 / 9.8:1 dark, on surface |
| color.scrim | rgba(15,14,23,0.90) | same | pause panel and touch editor over the game | dark text 16.1:1 on the opaque scrim colour; the 90 % alpha keeps it ≥ 4.5:1 over any picture (not measured per picture) |

Contrast ratios computed with the WCAG 2 relative-luminance formula (Python, 2026-12-08) for text, muted, on-primary, primary, focus and error pairs: all ≥ 4.5:1 in both themes.

## Typography

- **Families:** Lexend (OFL, bundled, Latin-extended) for every role; fallback the system sans (Roboto). Game titles stay in Lexend, never in a display or pixel face.
- **Scale (sp / line-height):** display 32/40 · title 22/28 · subtitle 18/24 · body 16/24 · label 14/20 · caption 12/16. Nothing below 12 sp; every size follows the system font scale (up to 200 %).
- **Weights:** 700 display, 600 titles and labels, 500 row labels, 400 body.
- **Figures:** tabular numerals for counts, sizes, times and slots.

## Spacing & shape

- **Base unit and scale:** 4 dp — 4 / 8 / 12 / 16 / 24 / 32 / 48. Screen gutters 16 dp on phones, 24 dp on tablet/TV.
- **Radii:** 12 dp controls and rows, 16 dp cards, groups and covers, 24 dp sheets and dialogs, full for buttons, chips and the tab pill.
- **Borders:** 1 dp `color.border` for dividers and around covers (so they keep their edges in light mode).
- **Elevation / shadows:** tonal only: background → surface → surface-high. No shadows.

## Density

Comfortable to spacious: expert players open the app many times a day for short sessions, often with a gamepad and at arm's length (product.md Users), so targets and covers are large. Rows 64 dp; minimum touch target 48 dp; covers 3:4, 150 dp wide on a phone, 170 dp from 600 dp and 190 dp from 840 dp wide, shrunk so a whole card fits 60 % of the window height (never below 96 dp) — see `.vibe/decisions/022-app-theme-tokens-and-focus.md`. Reading content is capped at 600 dp wide.

## Motion

- **Durations & easing:** 120 ms ease-out for state changes (focus, press, switch), 200 ms for panels and tab changes; nothing over 300 ms.
- **What animates:** the focused card or button grows to 1.04; switches slide; panels fade. Nothing loops or flashes.
- **Reduced motion:** with animations removed, every change is instant; the focus ring still appears.

## Iconography

Material Symbols Rounded, 24 dp, outlined; filled only for the selected tab and a favorite. An icon stands alone only with a content description and when its meaning is universal (back, search, favorite); "Open ROM" keeps its label.

## Imagery

Game covers only (libretro thumbnails) in a fixed 3:4 slot with a 1 dp frame; no cover → the initials on a hue placeholder in the same slot. No illustrations.

## Component intent

- **Buttons:** one filled primary per view (Play, Resume, Next); secondary = tonal (primary-container); destructive = outlined in `color.error` and grouped apart; all full-radius, 48 dp high.
- **Focus:** one shared focus treatment on every focusable: 3 dp `color.focus` ring, 2 dp offset, 4 dp `color.focus-halo`, following the shape, plus scale 1.04 (none with reduced motion). Selected is shown by a primary-container fill, never by a ring.
- **Inputs:** outlined field, label above, helper and error below; error in `color.error` with an icon.
- **Surfaces:** screens on background; settings grouped in surface panels with a primary-coloured group title; dialogs and sheets on surface with 24 dp radius; pause panel and touch editor on the scrim, dark palette.
- **Navigation:** bottom navigation bar in compact width, navigation rail in landscape, handheld, tablet and TV; the selected tab is a primary-container pill. Each screen has a title row (title + optional labelled action); sub-screens add a back arrow.
- **Status & feedback:** inline status lines with an icon (error, success, warning); no Toast for an error that needs reading.
- **Tables / lists:** 64 dp rows, 1 dp dividers inside a group, trailing value in muted tabular figures, chevron for rows that open a screen.

## Tone of content

Short and direct, from the player's side ("Resume", "Open ROM", "Cannot reach the config folder. Choose it again."); no jargon where a plain word exists.

## Source of truth

The tokens in the code are the source of truth: `app/src/main/kotlin/dev/neolao/omniretro/ui/Palette.kt` (colours) and `ui/OmniRetroTheme.kt` (type scale, shapes), per `.vibe/decisions/022-app-theme-tokens-and-focus.md`. This file is the design intent; when a value changes in the code, update it here in the same change.
