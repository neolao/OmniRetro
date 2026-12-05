---
status: done
depends_on: [001, 018]
---
# Build The APK On GitHub

## Description
GitHub builds the APK, so the owner can install OmniRetro on their phone without a local Android toolchain. Each push produces a debug APK to download, and each version tag publishes a signed release APK.

## Acceptance Criteria
- [x] Every push to `main` produces a debug APK downloadable from the workflow run
- [x] Debug APKs are signed with a fixed debug key from GitHub secrets (the same key can be given to local builds as Gradle properties or environment variables), so each new debug APK installs as an update over the previous one; without that key, the debug build falls back to the default debug key
- [x] Pushing a version tag (`v*`) publishes a GitHub release with the APK signed by the owner's private key
- [x] The signing keystore and passwords come from GitHub secrets only; a tag build without them fails with a clear message and publishes nothing
- [x] The README explains where to download the APKs and which secrets to set (release key and debug key)

## Notes
Reuses the signing setup of item 001 and the hardened workflow rules of item 018 (actions pinned to SHAs, secrets through `env:`, wrapper validated). The debug key is separate from the release key: a leaked debug key only exposes the test app (`dev.neolao.omniretro.debug`), never the published one. The cores are committed in the repository, so CI needs no extra download. Lemuroid's publish workflow (item 010 there) used shut-down artifact actions and an archived release action: do not copy it.

## Blocked
2026-12-05 — built and verified except the two paths that need the PO's secrets: the signed release on a v* tag and the fixed debug key on GitHub. Next step for the PO: set the secrets listed in the README ("APKs built by GitHub"), then push a version tag; then verify both signing certificates and close the item.
Unblocked 2026-12-05: secrets set by the PO; debug artifact signed CN=OmniRetro Debug; v0.1.0 release published with an APK signed CN=OmniRetro (SHA-256 2b6e8bec…611a68, same as the local release build).
