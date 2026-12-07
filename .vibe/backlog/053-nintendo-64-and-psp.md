---
status: todo
depends_on: [047]
---
# Nintendo 64 And PSP

## Description
OmniRetro plays Nintendo 64 and PSP games with bundled cores. The PSP core needs its own asset files, which OmniRetro extracts safely from a bundled archive.

## Acceptance Criteria
- [ ] A Nintendo 64 and a PSP test game start with sound, saves and save states
- [ ] The PSP core assets are extracted once into the app; an archive entry whose path leaves the target folder is rejected and the extraction reports it
- [ ] An interrupted extraction is redone at the next start instead of leaving the core with partial assets

## Notes
Replaces part of item 013. Lesson from Lemuroid item 004 (zip slip). Analog sticks on the touch controls stay in item 032; this item can rely on a gamepad.
