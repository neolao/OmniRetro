---
status: done
---
# Release Notes From Changelog

## Description
When a version tag is pushed, the GitHub release is created with its description filled with the changes since the previous version. Today the workflow only asks GitHub to generate notes, which are nearly empty because commits go straight to `main`, so the notes have to be written by hand afterwards.

## Acceptance Criteria
- [ ] After a `vX.Y.Z` tag is pushed, the GitHub release description lists the entries of the `## [X.Y.Z]` section of `CHANGELOG.md`, grouped by category (Added, Changed, Fixed…), without repeating the version heading.
- [ ] The description ends with a link comparing the previous version tag to `vX.Y.Z`; for the first version, it has no such link.
- [ ] When `CHANGELOG.md` has no section for the tagged version, the release is still created and its description falls back to the notes GitHub generates, with a warning in the workflow log.
- [ ] The release APK is still attached as `OmniRetro-vX.Y.Z.apk`, and the description of an existing release is not overwritten when the workflow is re-run.

## Notes
- The release job is in `.github/workflows/build-apk.yml` (step "Publish the release", which uses `gh release create --generate-notes`).
- `vibe:publish` already creates the release with the changelog section as notes when it runs first, so the workflow must not clobber or collide with a release that already exists.
- Previous version tag: the latest `v*` tag before the one pushed.
- Changelog format: Keep a Changelog, as in `CHANGELOG.md`.
