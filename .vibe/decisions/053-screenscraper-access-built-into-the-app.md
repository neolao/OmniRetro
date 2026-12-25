---
date: 2026-12-25
status: accepted
---
# The developer access of ScreenScraper is built into the app
**Context:** ScreenScraper refuses every call without a developer name and password (tried on 2026-12-25: 403, "Vérifier vos identifiants développeur"). ADR 052 made the player type them, so the option was only of use to someone who had asked for a developer access. The Product Owner wants a login and a password only.
**Decision:** The build puts one developer access, in the name of OmniRetro, into the APK. It comes from Gradle properties or environment variables, set from GitHub secrets, and never enters the repository. The player types only their own account, still optional. A build made without the access hides ScreenScraper and asks it nothing; the covers already found stay and can be deleted. A build given only one of the two values fails. The rest of ADR 052 stands.
**Reason:** Batocera does the same: its developer login is given at compile time from a file left out of its repository, and its player types only an account.
**Limits:** Anyone can extract the access from the APK, and ScreenScraper can then cut it for every player until a release brings a new one. Base64 in the resources only keeps special characters intact, it hides nothing. The debug APKs of `main` hold the access too, so that it can be tried before a release. A developer access typed in v0.18.0 stays unread in the private storage of the app.
**Rejected alternatives:** The player types the developer access (ADR 052); a server of ours that adds the access to each call (to run and pay for); no ScreenScraper.
