---
status: todo
---
# Import DeSmuME DSV Saves

## Description
Players coming from DeSmuME (or Lemuroid's old DS core) have `.dsv` saves: the raw save plus a 122-byte DeSmuME footer ending with `|-DESMUME SAVE-|`. OmniRetro reads `<game>.srm` only, so these saves are ignored today.

## Acceptance Criteria
- [ ] A `<game>.dsv` next to the DS game or in the save folder's `nds` subfolder is converted once into `<game>.srm` (footer removed) when no `.srm` exists yet, and the game loads it
- [ ] The `.dsv` file itself is never modified or deleted
- [ ] An existing `.srm` is never overwritten by a `.dsv`; a `.dsv` without the DeSmuME footer, or with a size that does not match its footer, is left alone and reported

## Notes
Verified by hand on 2026-12-09 on a Valkyrie Profile save: 65658 bytes = 65536 raw + 122 footer (info struct 65536, 65536, 0, 2, 65536, 0). Lemuroid's DesmumeMigrationHandler.kt does the same conversion. Item 054 (DS).
