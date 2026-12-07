---
status: done
depends_on: [004, 006]
---
# Choose The BIOS Folder

## Description
Some systems (PlayStation, Mega CD, Nintendo DS…) need BIOS files. The user chooses a folder holding them, for example the `bios` folder of a handheld synced with Syncthing, and OmniRetro reads them in place, without copying them.

## Acceptance Criteria
- [ ] User can pick a BIOS folder through the system folder picker in the settings, and the choice survives an app restart and a phone reboot
- [ ] BIOS files are recognized by checksum whatever their file name, in the BIOS folder and in the ROM folders, and the settings list per system which BIOS are found and which are missing
- [ ] A BIOS added to or removed from the folder while OmniRetro is closed is taken into account at the next launch
- [ ] When the BIOS folder is no longer accessible, the user is told and asked to pick it again

## Notes
Same folder-access mechanism as the save folder (item 004). If a core needs the BIOS as a real file path rather than a stream, the file may have to be exposed to the core through a temporary copy: settle this in framing. Lemuroid copied BIOS found in ROM folders into the app (`BiosManager`, with an unclosed stream: its item 006).
