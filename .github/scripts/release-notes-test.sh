#!/bin/sh
# Tests release-notes.sh against changelog fixtures: run it with `sh .github/scripts/release-notes-test.sh`.
set -u

here=$(cd "$(dirname "$0")" && pwd)
script="$here/release-notes.sh"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
failures=0
repo=https://github.com/o/r

fail() {
  echo "FAIL: $1"
  failures=$((failures + 1))
}

# run_script <args...>: stores stdout in $work/out and the exit code in $code
run_script() {
  code=0
  "$script" "$@" >"$work/out" 2>"$work/err" || code=$?
}

assert_code() {
  if [ "$code" -ne "$1" ]; then
    fail "$2: exit $code, expected $1"
  fi
}

assert_out() {
  printf '%s\n' "$1" >"$work/expected"
  if ! cmp -s "$work/expected" "$work/out"; then
    fail "$2: unexpected output"
    diff "$work/expected" "$work/out"
  fi
}

changelog="$work/CHANGELOG.md"
cat >"$changelog" <<'EOT'
# Changelog

## [Unreleased]

### Added
- Not released yet.

## [10.2.0] - 2026-03-01

### Added
- Ten.

## [0.2.01] - 2026-02-01

### Added
- Zero two zero one.

## [0.2.0] - 2026-01-01

### Added
- First thing.
- Second thing.

### Fixed
- A fix.

## [0.1.0] - 2025-12-01

### Added
- Old.

[Unreleased]: https://example.com/compare/v0.2.0...HEAD
[0.2.0]: https://example.com/compare/v0.1.0...v0.2.0
EOT

run_script v0.2.0 v0.1.0 "$repo" "$changelog"
assert_code 0 "nominal"
assert_out "### Added
- First thing.
- Second thing.

### Fixed
- A fix.

**Full Changelog**: $repo/compare/v0.1.0...v0.2.0" "nominal"

run_script v0.1.0 "" "$repo" "$changelog"
assert_code 0 "first version"
assert_out "### Added
- Old." "first version"

run_script v9.9.9 v0.2.0 "$repo" "$changelog"
assert_code 3 "missing section"

run_script vUnreleased "" "$repo" "$changelog"
assert_code 3 "Unreleased is not a version"

printf '## [1.0.0] - 2026-01-01\n\n\n## [0.9.0]\n- x\n' >"$work/empty.md"
run_script v1.0.0 v0.9.0 "$repo" "$work/empty.md"
assert_code 3 "heading-only section"

printf '## [0.2.01]\n- a\n' >"$work/lookalike.md"
run_script v0.2.0 "" "$repo" "$work/lookalike.md"
assert_code 3 "0.2.0 must not match 0.2.01"

printf '## [10.2.0]\n- a\n' >"$work/lookalike.md"
run_script v0.2.0 "" "$repo" "$work/lookalike.md"
assert_code 3 "0.2.0 must not match 10.2.0"

printf '## [1.0.0]\n- a\n[1.0.0]: https://example.com\n' >"$work/links.md"
run_script v1.0.0 "" "$repo" "$work/links.md"
assert_code 0 "links"
assert_out "- a" "last section stops before link references"

# The limit counts the printed notes without their final newline: body, blank line, compare link.
# make_long_changelog <body-length>: a 1.0.0 section whose body is one line of that many characters.
make_long_changelog() {
  {
    printf '## [1.0.0]\n- '
    head -c "$(($1 - 2))" /dev/zero | tr '\0' a
    printf '\n'
  } >"$work/long.md"
}

link=$(printf '**Full Changelog**: %s/compare/v0.9.0...v1.0.0' "$repo")
link_length=$(printf '%s' "$link" | wc -m)
body_at_limit=$((125000 - 2 - link_length))

make_long_changelog "$body_at_limit"
run_script v1.0.0 v0.9.0 "$repo" "$work/long.md"
assert_code 0 "notes of exactly 125000 characters"

make_long_changelog "$((body_at_limit + 1))"
run_script v1.0.0 v0.9.0 "$repo" "$work/long.md"
assert_code 3 "notes of 125001 characters"
if ! grep -q 'over the 125000' "$work/err"; then
  fail "notes of 125001 characters: stderr must name the limit"
fi

# Characters, not bytes: 60000 "▶" weigh 180000 bytes but stay under the limit.
{
  printf '## [1.0.0]\n- '
  i=0
  while [ "$i" -lt 600 ]; do
    printf '%s' '▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶▶'
    i=$((i + 1))
  done
  printf '\n'
} >"$work/wide.md"
LC_ALL=C run_script v1.0.0 "" "$repo" "$work/wide.md"
assert_code 0 "multibyte notes under the limit, in the C locale"

run_script v0.2.0 "" "$repo" "$work/absent.md"
assert_code 2 "unreadable changelog"

run_script v0.2.0
assert_code 2 "missing arguments"

if [ "$failures" -ne 0 ]; then
  echo "$failures failure(s)"
  exit 1
fi
echo "release-notes tests passed"
