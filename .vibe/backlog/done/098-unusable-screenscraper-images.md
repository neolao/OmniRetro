---
status: done
depends_on: [097]
---
# Unusable ScreenScraper Images Not Asked Again

## Description
When ScreenScraper knows a game but the image it gives is missing or is not an image, OmniRetro keeps nothing and asks both the game and the image again after every restart. These are useless requests, which the developer request form commits to avoid.

## Acceptance Criteria
- [x] A game whose cover address answers "not found", or answers something that is not an image, is not asked again for 30 days, even after a restart of the app.
- [x] A download that fails because of the network, or a cover that cannot be written on the device, is still tried again after a restart.
- [x] The search goes on with the next game in every case.

## Notes
`downloadImage` in `cover/ScreenScraperClient.kt` returns null for every failure, so `CoverFetcher.keep` cannot tell a missing image from a network failure. Reuses the memory of unanswered games added by item 097.
