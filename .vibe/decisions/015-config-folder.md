---
date: 2026-12-05
status: accepted
---
# Game And System Settings In A Chosen Config Folder

**Context:** Item 028 lets the player keep per-system and per-game settings (core options, picture settings) in a folder synced by a tool such as Syncthing, while device-tied settings stay on the phone.
**Decision:** When a config folder is chosen (through the same folder port as the save folder), it becomes the only place those settings are read from and written to: one file per system (`systems/<system>.json`) and one per game named after its ROM file (`games/<system>/<rom name>.json`, the game-config format of item 027, so a file can be shared as is); files are read fresh at each game start and each settings screen opening, Syncthing conflict copies are ignored, and an unreachable folder is reported and never replaced by local writes. On first choice, files already in the folder win, and local settings missing from the folder are copied into it. Touch layouts and profiles, gamepad settings and every other device setting stay in the local settings file.
**Reason:** One source of truth per setting avoids two copies drifting; reading fresh makes a file changed by another device apply at the next start; keeping the item 027 format means no conversion between sharing and syncing.
**Rejected alternatives:** Mirroring the local store into the folder (two copies to reconcile on every change); one big file for all games (every game change rewrites the file and multiplies Syncthing conflicts); asking the player which side wins on first choice (the folder's files are usually the ones another device already set).
