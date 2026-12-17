---
date: 2026-12-17
status: accepted
---
# French translation through values-fr, checked by a JVM test
**Context:** Backlog item 037 puts the app in French on a French phone and asks that no user-facing text be hardcoded, "checked by lint".
**Decision:** French lives in `res/values-fr/strings.xml`, mirroring every key of `res/values/strings.xml`. Android 13+ per-app language comes from `res/xml/locales_config.xml` referenced by `android:localeConfig`, without AppCompat. Pure code receives user text from its caller (a lambda or template), as `stateRows` does with its date formatter. A JVM unit test, run by `testDebugUnitTest` in CI, fails when a default string has no French entry (or the reverse), when placeholders differ, or when a Kotlin UI call carries a plain-text literal (slots covered: `Text(`, `text`/`contentDescription`/`label`/`title =` and `Toast.makeText`, also when the call is wrapped over several lines). Generated touch profile names are stored in the language of their creation and never re-translated.
**Reason:** Android lint's `HardcodedText` only sees XML layouts, not Compose string literals; `lintDebug` does not run offline here and is not part of CI, and it would first need the NewApi errors of item 055 fixed. A test reading the sources, like `KnownSystemsTest`, runs where every other check runs.
**Rejected alternatives:** Android lint with `MissingTranslation` as error (blind to Compose literals, not in CI); AppCompat per-app locale for Android < 13 (a new dependency for a bonus the PO marked NICE); a translation platform such as Crowdin (two languages only).
