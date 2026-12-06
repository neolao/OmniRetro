---
date: 2026-12-06
status: accepted
---
# Update flow held by a ViewModel
**Context:** ADR 017 put the update flow's pure state machine in `update/` and had the launcher activity run its effects. Run on a device, an open "Update available" dialog and a running download were lost on a rotation, because the activity is recreated.
**Decision:** The pure states and transitions stay in `update/` (as in 017), together with the GitHub request and the APK download (`update/GitHubReleases.kt`, `HttpURLConnection` on https URLs only). The flow state, the launch check, the remembered release and the download job live in `home/UpdateModel`, an `AndroidViewModel` that outlives a rotation; the launcher activity only opens the Android installer and the "install unknown apps" setting, and renders the state.
**Reason:** A ViewModel is the platform's way to keep state and running work across a configuration change; the rules that matter stay testable on the JVM in the pure package.
**Rejected alternatives:** Keeping the state in the activity (dialog and download lost on rotation); holding it in the application object (outlives the screen, so a dialog could come back after the player left); saving the state in the instance bundle (restores a dialog but not a running download).
