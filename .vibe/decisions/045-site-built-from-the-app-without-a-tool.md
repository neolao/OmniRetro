---
date: 2026-12-22
status: accepted
---
# Site built from the app, without a site tool
**Context:** Item 067 asks for an attractive public page, in English and French, with nothing to edit at each release.
**Decision:** `site/` holds one template, one style sheet, one text file per language and the screenshots; `site/build.py` (Python standard library) fills the template with the consoles read from the texts of the app, the fonts and icon of the app, and the version, sizes and links of the latest GitHub release. Anything missing stops the build. `site.yml` publishes to GitHub Pages when the site or the texts of the app change on main, and after each successful build of a version tag; a failed build leaves the published site as it is. The page runs no script and loads nothing from another site. Screenshots show freely licensed games only, credited in the footer.
**Reason:** The consoles and version cannot drift from the app, and there is no dependency to keep up to date.
**Rejected alternatives:** A site generator (a dependency for two pages); a page filled from the README (its feature list is far too long for a visitor); a script asking GitHub for the latest release in the browser (a request to another site, and no link without script).
