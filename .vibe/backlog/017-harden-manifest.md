---
status: todo
depends_on: [015, 016]
---
# Harden Manifest And Permissions

## Description
The app keeps only what it needs: no cloud backup of its data, no cleartext traffic, and each permission justified.

## Acceptance Criteria
- [ ] App data is excluded from Android backups
- [ ] Cleartext network traffic is refused by the network security configuration
- [ ] Each permission declared in the manifest is used by a feature, and a comment names it

## Notes
Lesson from Lemuroid item 008. Done after items 015 and 016, which add permissions and exported components.
