---
status: done
depends_on: [005]
---
# Sync Saves With Google Drive

## Description
As in Lemuroid, the user can sync saves and states with their Google Drive account, as an alternative to a folder synced by another tool. The owner will not use it, so it must stay optional and add nothing to the build they install.

## Acceptance Criteria
- [ ] User can sign in to a Google account from the settings, and saves and states are then uploaded and downloaded with Drive before a game starts (waiting at most 20 seconds) and whenever the library comes back on screen, which includes the return from a game
- [ ] When the same save changed on both sides, the most recent one is kept and the other is not lost silently (kept as a copy or reported)
- [ ] A sync failure (no network, revoked access) is reported to the user and never deletes or overwrites a local save
- [ ] The build the owner installs contains no Google Play Services or Drive dependency: Drive sync lives in a separate product flavor

## Notes
Lemuroid did this in its `play` flavor (`SaveSyncManagerImpl`, Google Play Services); its item 015 showed a Drive client rebuilt several times per sync and files uploaded one by one, so build one client per sync. Decide in framing how it combines with the user-chosen folder of item 004 (Drive mirrors that folder, or replaces it).
