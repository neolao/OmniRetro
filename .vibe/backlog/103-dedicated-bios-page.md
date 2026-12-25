---
status: todo
---
# Dedicated BIOS Page In Settings

## Description
In Settings, the BIOS section of the Folders group lists every BIOS file of every console with its status, which makes the screen very long. The BIOS folder row stays in Settings, and the list moves to a page of its own, opened like a console's page.

## Acceptance Criteria
- [ ] The Folders group of Settings keeps the BIOS folder row and shows, in one row, a summary of the BIOS files (for example how many are found and how many required ones are missing); the per-console list is no longer there.
- [ ] Touching that row opens a BIOS page with the same list as today: each console, each file, its status, and "checking" while it refreshes.
- [ ] Back on that page, or the system Back, returns to Settings with the focus on the row that opened it, with touch, a gamepad and a TV remote.
- [ ] The page and the summary read well in French and English at font scale 1.3; the status lines keep their live announcement for TalkBack.

## Notes
Product Owner, 2026-12-25: "la section BIOS prend trop de place, créé une page dédiée". Today: `settings/BiosSection.kt` (`BiosSection`, `BiosStatusLine`, `MissingBios`) used in `settings/SettingsScreen.kt` under `GroupSubtitle(settings_bios_folder)`. A console's page opens through the `opened` / `lastOpened` state of `SettingsScreen` (`ConsoleScreen`): reuse that pattern and the shared header. The BIOS folder row (`BiosFolderRow`) is also used by the setup screen: it must not change there. Update `.ux/inventory.md` and `.vibe/modules/settings.md`.
