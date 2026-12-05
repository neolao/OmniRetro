---
status: in_progress
depends_on: [004, 023]
---
# Choose The Config Folder

## Description
The user chooses a folder where OmniRetro keeps its game and system settings, so a tool such as Syncthing carries them from one device to another, like saves. Settings tied to the device itself stay local.

## Acceptance Criteria
- [ ] User can pick a config folder through the system folder picker in the settings, and the choice survives an app restart and a phone reboot
- [ ] Per-system and per-game settings (core options, display settings) are written to that folder as readable files, per-game ones named after the ROM file, and are the ones used at the next game start
- [ ] A settings file changed in the folder by another device while OmniRetro is closed is the one applied at the next launch; Syncthing conflict files (`*.sync-conflict-*`) are ignored
- [ ] Touch control layout and gamepad bindings stay on the device and are never written to the folder
- [ ] When the folder is no longer accessible, the user is told and asked to pick it again; settings are not silently written elsewhere

## Notes
Same folder-access mechanism as the save folder (item 004). Use the same file format as the shared game config (item 027) so a file from the folder can be shared as is. Open question for framing: when a folder is first chosen and already holds settings from another device, which side wins.
