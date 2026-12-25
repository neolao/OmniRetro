---
status: in_progress
---
# Unanswered Game Blocks The Covers Of The Others

## Description
Bug seen on 2026-12-25 with the real ScreenScraper service: for some games the service accepts the connection and never answers. The search then pauses with that game still first in the queue, so each return to the app asks it again, waits again, and no other game ever gets its cover.

## Acceptance Criteria
- [ ] When ScreenScraper does not answer for one game, the next games are still asked and get their covers.
- [ ] When ScreenScraper answers for no game at all (service down, no network), the search still pauses after a few tries instead of asking the whole library.
- [ ] A game left without an answer is not asked again at each return to the app, but is tried again later.

## Notes
Observed on the emulator with the APK built by GitHub: the first game asked after a start on the Home screen (nestest.nes, ucity.gbc and engine3d.gba are the candidates; which one was not checked) got no answer in 15 s, then in 60 s. Seven known Game Boy Advance CRCs were answered within seconds, two of them with a cover. `CoverFetcher.pause` puts the game back first. The read timeout was raised from 15 to 60 s in b062d2c on the assumption of a slow service: the test did not confirm that it helps, so review it with this item (with its CHANGELOG line). Related: ADR 052 and 054.
