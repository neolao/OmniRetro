---
status: in_progress
---
# Continuous Integration Checks

## Description
Every push runs the tests, the lint and the debug build, with a supply chain the owner can trust.

## Acceptance Criteria
- [ ] A CI workflow runs `ktlintCheck`, `testDebugUnitTest` and `assembleDebug` on every push and fails when one fails
- [ ] Actions are pinned to commit SHAs, and secrets reach scripts only through `env:`
- [ ] The Gradle wrapper declares `distributionSha256Sum` and CI validates the wrapper jar
- [ ] A dependency vulnerability scan runs and its findings fail the build above a set severity

## Notes
Lessons from Lemuroid items 010 and 011.
