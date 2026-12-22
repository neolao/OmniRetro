---
status: in_progress
---
# Polish The GitHub README

## Description
The README is the project's front page on GitHub. It should present OmniRetro well to someone discovering it: a clear pitch, screenshots, a short feature list, the supported consoles, how to install and where to find help.

## Acceptance Criteria
- [ ] The top of the README gives a one-sentence pitch, a screenshot or two and a download link to the latest release, before any detailed list
- [ ] The supported consoles and the main features are shown in a scannable way (a table or a short list), with the long feature details kept below
- [ ] Installation, first launch and where the ROM, save and BIOS folders go are explained in a few steps a newcomer can follow without other documents
- [ ] The managed sections of `vibe:docs` keep being regenerated without losing the hand-written parts, and every claim in the README matches the app

## Notes
The README has `vibe:` managed sections (features, install, usage, docs index): hand-written content goes outside the markers. Open questions: screenshots (taken on the emulator or a device, light and dark), badges (CI, release), a licence line, a short "why OmniRetro" against RetroArch. Related: item 067 (static site).
