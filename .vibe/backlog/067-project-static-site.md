---
status: todo
---
# Project Static Site

## Description
A public static web page presents OmniRetro: what it is, its features, screenshots, supported consoles and a download link to the latest release. It makes the project easy to find and share beyond the GitHub repository page.

## Acceptance Criteria
- [ ] A visitor opening the site sees what OmniRetro is, its main features, the supported consoles and screenshots, in a page that reads well on a phone and on a desktop browser
- [ ] The page has a download button that points to the latest GitHub release APK, and the link keeps working after a new release without editing the site
- [ ] The site is published automatically from the repository (for example GitHub Pages) when its sources change on main, and a failed build does not replace the published site
- [ ] The site texts and the supported consoles list come from, or match, the README and the changelog, with nothing to update by hand at each release beyond what the release already writes

## Notes
Open questions: hosting (GitHub Pages or another), site language (English like the README, French too?), whether the site builds from the README or is hand-written, a custom domain, and the look (reuse the app's Console style from `.ux/style.md`). No web analytics or third-party trackers unless asked. Related: item 068 (README polish).
