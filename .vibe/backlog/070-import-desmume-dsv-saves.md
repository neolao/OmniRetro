---
status: todo
---
# Import DeSmuME DSV Saves

## Description
Players coming from DeSmuME (or Lemuroid's old DS core) have `.dsv` saves: the raw save plus a 122-byte DeSmuME footer ending with `|-DESMUME SAVE-|`. OmniRetro reads `<game>.srm` only, so these saves are ignored today.

## Acceptance Criteria
- [ ] When a DS game starts with no `<game>.srm` but a `<game>.dsv` next to the game or in the save folder's `nds` subfolder, OmniRetro offers to convert it; on yes it writes `<game>.srm` (footer removed) and the game loads it
- [ ] On no, nothing is written and the game starts without the save
- [ ] The `.dsv` file itself is never modified or deleted
- [ ] An existing `.srm` is never overwritten by a `.dsv`; a `.dsv` without the DeSmuME footer, or with a size that does not match its footer, is left alone and reported

## Notes
PO 2026-12-09: the conversion is offered, never silent. Verified by hand on 2026-12-09 on a Valkyrie Profile save: 65658 bytes = 65536 raw + 122 footer (info struct 65536, 65536, 0, 2, 65536, 0). Lemuroid's DesmumeMigrationHandler.kt does the same conversion. Item 054 (DS).
