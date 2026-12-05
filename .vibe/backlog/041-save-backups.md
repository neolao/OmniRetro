---
status: in_progress
depends_on: [040]
---
# Keep Backups Of Overwritten Saves

## Description
No check from outside the game can prove a save was recognized, so a save must never be lost even when detection misses a case. Before a play session first writes over an existing `.srm`, the app keeps a copy of the previous file, and the player can put it back from the game menu.

## Acceptance Criteria
- [ ] Before the first write of a session over an existing `.srm`, the previous file is copied to a backup location; later writes of the same session do not add copies
- [ ] The 3 most recent backups of each game are kept; older ones are deleted
- [ ] "Restore previous save" in the game menu (long press) lists the backups with their date and size and puts the chosen one back after a confirmation; the save it replaces is itself backed up first
- [ ] A backup that cannot be written stops the session from overwriting the original (the progress is set aside and the player is told), never the reverse

## Notes
PO decision 2026-12-05 after fix 040: "il faut un moyen sûr de savoir si la sauvegarde s'ouvre"; only the game knows, so the guarantee is that nothing is lost. Backups must stay out of Syncthing conflicts and must not be mistaken for saves by the library or the save protocol (`.syncthing.*` scratch names, set-aside folder: see save module).
