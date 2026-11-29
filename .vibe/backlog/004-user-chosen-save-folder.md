---
status: in_progress
depends_on: [003]
---
# Choose The Save Folder

## Description
Top priority. The user chooses the folder where OmniRetro stores its saves, so a tool such as Syncthing can sync them between devices. This is the feature upstream Lemuroid lacks and the reason OmniRetro exists.

## Acceptance Criteria
- [ ] A settings screen, reachable from the home screen, exists and holds the save folder as its first entry
- [ ] User can pick any folder through the system folder picker in the settings, and the choice survives an app restart and a phone reboot
- [ ] Save RAM files are written in one subfolder per system of that folder, named after the ROM file (`<system>/<rom name>.srm`), so the same game on two devices uses the same path
- [ ] A save file changed in the folder by another app while OmniRetro is closed is the one loaded at the next game start
- [ ] When the folder is no longer accessible (permission revoked, folder deleted), the user is told and asked to pick a folder again; no save is silently written elsewhere

## Notes
Open question for framing: the subfolder name of each system (for example the short names of the ROM folders such as `gba`, `psx`, as on RetroArch-based handhelds). The settings screen created here is where later items add their entries. Storage Access Framework tree URI with a persisted permission. Open question for implementation: offer to move existing saves when the folder changes. Lemuroid reference: upstream PR #1080 (`Swordfish90/Lemuroid`). Syncthing conflict files (`*.sync-conflict-*`) must be ignored, not loaded.
