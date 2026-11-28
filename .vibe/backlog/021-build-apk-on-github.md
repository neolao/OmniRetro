---
status: todo
depends_on: [001, 018]
---
# Build The APK On GitHub

## Description
GitHub builds the APK, so the owner can install OmniRetro on their phone without a local Android toolchain. Each push produces a debug APK to download, and each version tag publishes a signed release APK.

## Acceptance Criteria
- [ ] Every push to `main` produces a debug APK downloadable from the workflow run
- [ ] Pushing a version tag (`v*`) publishes a GitHub release with the APK signed by the owner's private key
- [ ] The signing keystore and passwords come from GitHub secrets only; a tag build without them fails with a clear message and publishes nothing
- [ ] The README explains where to download the APK and which secrets to set

## Notes
Reuses the signing setup of item 001 and the hardened workflow rules of item 018 (actions pinned to SHAs, secrets through `env:`, wrapper validated). The cores are committed in the repository, so CI needs no extra download. Lemuroid's publish workflow (item 010 there) used shut-down artifact actions and an archived release action: do not copy it.
