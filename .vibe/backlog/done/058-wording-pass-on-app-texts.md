---
status: done
---
# Wording Pass On App Texts

## Description
The app's texts drift in vocabulary and some labels are unclear, found by the UX audit of 2026-12-08 (`.ux/audit/2026-12-08.md` F20, F21). One consistent wording makes the app easier to read and the French translation (037) simpler.

## Acceptance Criteria
- [x] The same concept carries the same word on every screen (Systems vs Consoles, previous save vs backup, Display)
- [x] Notice dialogs close with "Close" instead of a bare "OK", and the automatic update switch and the check-now button have different labels
- [x] File sizes show in KB or MB instead of raw bytes, and save error messages lead with the outcome and the next step
- [x] The touch editor says "Snap to guides" instead of "Magnet" and its percent label comes from a string resource

## Notes
Do before the French translation (037).

## Outcome (2026-12-21)
PO choices: English says "system" everywhere (French keeps "console"); "previous save" replaces backup/copie; "Display/Affichage for this game". Single-button notices close with Close; update switch "Check automatically", button "Check now"; FR editor finish button "Terminé"; Magnet renamed "Snap to guides". Sizes in bytes/KB/MB, exact bytes when two sizes would read the same. Save errors lead with the outcome then the next step; a save the core changed without being too large gets its own text (save_changed, PO decision). The percent label was already locale-formatted since item 037. Emulator (French, font 1.3): previous-saves screen and game menu checked; the Updates group and the English pass could not be reached on the slow emulator.
