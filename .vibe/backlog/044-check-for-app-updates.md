---
status: todo
---
# Check For App Updates

## Description
The released OmniRetro app checks GitHub Releases for a newer version, at launch (at most once a day) and on demand from Settings, and offers to install it: the APK is downloaded and the Android installer opens for the player to confirm. Today a player has to watch the releases page and sideload each new APK by hand.

## Acceptance Criteria
- [ ] With a newer release published, the released app shows "Update available" at launch (checked at most once a day); "Update" downloads the release APK and opens the Android installer, and "Later" closes the message, which comes back at each launch until the update is installed.
- [ ] A "Check for updates" button in Settings checks at once and says whether the app is up to date or offers the update.
- [ ] A "Check for updates" switch in Settings, on by default, stops every automatic check (no network request at launch when off); the debug app never checks.
- [ ] A failed check at launch (no network, GitHub unreachable) shows nothing and is retried at the next launch; a failed check from the Settings button, or a failed download, shows a clear error with Retry.

## Notes
Decisions (PO, 2026-12-06): download then install, not a link only (⚖️ SHOULD); launch check plus Settings button (⚖️ SHOULD); switch on by default, like "Download covers" (⚖️ SHOULD); release build only, debug never checks (✨ NICE); failures silent at launch, explicit on demand; "Later" asks again at each launch.
Context: releases are public GitHub releases with `OmniRetro-vX.Y.Z.apk`, signed with the release key (`.github/workflows/build-apk.yml`); the app already declares INTERNET and has a non-exported FileProvider. Installing needs REQUEST_INSTALL_PACKAGES and the player's one-time "install unknown apps" permission; item 017 requires each manifest permission to name the feature that uses it. The app must stay fully usable offline (ADR 004). A newer release only installs over the app when signed with the same key.
