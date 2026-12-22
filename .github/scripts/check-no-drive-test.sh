#!/bin/sh
# Tests check-no-drive.sh against small archives: run it with `sh .github/scripts/check-no-drive-test.sh`.
set -u

script="$(cd "$(dirname "$0")" && pwd)/check-no-drive.sh"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cd "$work" || exit 1
failures=0

# expect <pass|fail> <description> <apk>
expect() {
  got=pass
  "$script" "$3" >out 2>&1 || got=fail
  if [ "$got" != "$1" ]; then
    echo "FAIL: $2: $got, expected $1"
    cat out
    failures=$((failures + 1))
  fi
  if [ "$got" = fail ] && ! grep -q '^::error::' out; then
    echo "FAIL: $2: no error message"
    failures=$((failures + 1))
  fi
}

printf 'nothing special' >classes.dex
zip -q clean.apk classes.dex
printf 'x\0https://oauth2.googleapis.com\0' >classes2.dex
zip -q drive.apk classes.dex classes2.dex
printf 'Lcom/google/android/gms/drive/Drive;' >classes2.dex
zip -q gms.apk classes.dex classes2.dex
touch readme
zip -q empty.apk readme

expect pass "an APK without Google code" clean.apk
expect fail "the sign-in address in a second dex" drive.apk
expect fail "Google Play Services" gms.apk
expect fail "an APK without code" empty.apk
expect fail "no such file" absent.apk

if [ "$failures" -ne 0 ]; then
  exit 1
fi
echo "check-no-drive.sh: all tests passed"
