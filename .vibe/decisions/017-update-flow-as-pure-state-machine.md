---
date: 2026-12-06
status: superseded by 018
---
# Update flow as a pure state machine
**Context:** The released app checks GitHub releases for a newer version, at launch (silently) and from a Settings button (with errors and Retry), then downloads the APK and hands it to the Android installer, possibly after the "install unknown apps" permission.
**Decision:** The flow is a sealed set of states with pure transitions in the Android-free `update/` package, like `game/PauseNavigation`; the launcher activity only runs the effects (HTTPS request, download, installer, permission screen) and renders the state. The release is read from `/releases/latest` with `HttpsURLConnection` and the APK goes through the existing `cache/shared/` FileProvider.
**Reason:** Screens are not unit-tested in this repo, so the rules that matter (silent at launch vs explicit on demand, Later, Cancel, resuming after the permission screen) must live where JVM tests reach them; no new dependency is needed for one small JSON request.
**Rejected alternatives:** Flow held as ad-hoc state in the activity (its rules untested); a PackageInstaller session streaming the APK (a receiver and a second install path, testable only on a device); a new HTTP library (dependency and lockfile cost for one request).
