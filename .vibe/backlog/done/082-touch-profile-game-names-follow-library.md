---
status: done
depends_on: [081]
---
# Touch Profile Game Names Follow Library

## Description
In Settings, a touch profile lists the games it is assigned to by the name stored when it was assigned. Profiles assigned before item 081 still show the file-derived name ("gridlee", "sf2ceua") instead of the library name ("Gridlee"). Show each assigned game under its current library name, so the player recognises it.

## Acceptance Criteria
- [ ] A game assigned to a touch profile before item 081 is listed under its library name (FBNeo title for an arcade game, database title or file name otherwise)
- [ ] A game assigned after item 081 is still listed under its library name
- [ ] A game assigned to a profile but no longer in the library is listed under the name stored at assignment

## Notes
Raised by the PO after item 081 (2026-12-14). The assignment keeps the game's key next to the stored name, so the library title can be looked up by key.
