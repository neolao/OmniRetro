---
status: in_progress
---
# Sign Release APK With Private Key

## Description
The app is installed on the owner's phone, so release builds must be signed with a private key that never lives in the repository. Lemuroid hardcoded its signing passwords and committed its keystore; OmniRetro starts clean.

## Acceptance Criteria
- [ ] `./gradlew assembleRelease` produces a signed APK when the keystore path and passwords are given as Gradle properties or environment variables
- [ ] The same command fails with a message naming the missing property when one is absent
- [ ] No keystore file and no password is tracked in git
- [ ] The README explains how to create the keystore and build the release APK

## Notes
Lesson from Lemuroid backlog item 007.
