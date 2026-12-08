---
status: in_progress
---
# Visual Design Pass On Menus

## Description
The menus get a consistent look of their own instead of the default Material look: the library tabs (Home, Systems, Search, Settings), the Settings screens, the first-launch setup and the in-game pause menu. The work starts from a UX audit of the current screens and a visual direction the user chooses.

## Acceptance Criteria
- [ ] A UX audit of the current screens lists their problems by priority before any change
- [ ] The user picks one visual direction (colours, typography, spacing, components) among previewed options, and it is written down as the project's style
- [ ] The library tabs, Settings screens, setup steps and pause menu all use that style, checked on the emulator in portrait and landscape
- [ ] Text stays readable and every control keeps a comfortable touch size after the change

## Notes
The `ux` plugin skills fit this item: `ux:audit` for the audit, `ux:style` for the visual direction, then `ux:implement`. No `.ux/` folder exists yet. The French translation (037) is separate.
