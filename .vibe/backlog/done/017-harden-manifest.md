---
status: done
depends_on: [016]
---
# Harden Manifest And Permissions

## Description
The app keeps only what it needs: no cloud backup of its data, no cleartext traffic, and each permission justified.

## Acceptance Criteria
- [x] App data is excluded from Android backups
- [x] Cleartext network traffic is refused by the network security configuration
- [x] Each permission declared in the manifest is used by a feature, and a comment names it

## Notes
Lesson from Lemuroid item 008. Done after item 016, which adds permissions and exported components.

## Outcome (2026-12-21)
Cloud backup (allowBackup=false) and cleartext refusal (usesCleartextTraffic=false, manifest attribute rather than a network security config) were already in place. Added data extraction rules blocking Android 12+ cloud backup and phone-to-phone transfer (PO decision), and a comment on each declared permission; library-merged permissions are left uncommented (PO decision). ManifestTest guards all of it. Emulator: `bmgr backupnow` answers "Backup is not allowed". No CHANGELOG entry: nothing visible to the player.
