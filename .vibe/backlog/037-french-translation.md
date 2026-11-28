---
status: todo
depends_on: [007]
---
# French Translation

## Description
OmniRetro's interface is available in English and French, following the phone's language.

## Acceptance Criteria
- [ ] On a phone set to French, every screen, message and setting of the app is in French
- [ ] On a phone set to any other language, the app is in English
- [ ] No user-facing text is hardcoded in the code: all of it lives in translatable resources, checked by lint

## Notes
Lemuroid used Crowdin for community translations; a plain `values-fr` resource folder is enough for two languages. Every later item adds its French strings.
