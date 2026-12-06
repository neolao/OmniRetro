#!/bin/sh
# Prints the GitHub release notes of a version: its CHANGELOG.md section, then a link to the full comparison.
# Usage: release-notes.sh <version-tag> <previous-tag-or-empty> <repo-url> <changelog>
# Exit 2: bad usage or unreadable changelog. Exit 3: section missing, empty or over the 125000-character limit.
set -eu

if [ "$#" -ne 4 ]; then
  echo "Usage: release-notes.sh <version-tag> <previous-tag-or-empty> <repo-url> <changelog>" >&2
  exit 2
fi

tag="$1"
previous="$2"
repo_url="$3"
changelog="$4"
max_length=125000

if [ ! -r "$changelog" ]; then
  echo "Unreadable changelog: $changelog" >&2
  exit 2
fi

version="${tag#v}"

# Only a numbered version has notes: "## [Unreleased]" is never a release.
case "$version" in
  *[!0-9.]* | "")
    echo "No notes for $tag in $changelog: not a numbered version" >&2
    exit 3
    ;;
esac

# Section body: from the heading to the next "## " heading or link reference, without leading blank lines.
body=$(awk -v heading="## [$version]" '
  index($0, heading) == 1 { inside = 1; next }
  inside && (index($0, "## ") == 1 || $0 ~ /^\[[^]]+\]: /) { exit }
  inside && started == 0 && $0 ~ /^[ \t]*$/ { next }
  inside { started = 1; print }
' "$changelog")

if [ -z "$(printf '%s' "$body" | tr -d ' \t\n')" ]; then
  echo "No notes for $tag in $changelog" >&2
  exit 3
fi

# The limit counts the printed notes without their final newline.
notes="$body"
if [ -n "$previous" ]; then
  notes=$(printf '%s\n\n**Full Changelog**: %s/compare/%s...%s' "$body" "$repo_url" "$previous" "$tag")
fi

length=$(printf '%s' "$notes" | LC_ALL=C.UTF-8 wc -m)
if [ "$length" -gt "$max_length" ]; then
  echo "Notes for $tag in $changelog are $length characters, over the $max_length limit" >&2
  exit 3
fi

printf '%s\n' "$notes"
