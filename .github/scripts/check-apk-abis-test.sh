#!/bin/sh
# Tests check-apk-abis.sh against small archives: run it with `sh .github/scripts/check-apk-abis-test.sh`.
set -u

script="$(cd "$(dirname "$0")" && pwd)/check-apk-abis.sh"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cd "$work" || exit 1
failures=0

for abi in arm64-v8a x86_64 armeabi-v7a; do
  mkdir -p "app/src/main/jniLibs/$abi" "lib/$abi"
  for core in one two; do
    touch "app/src/main/jniLibs/$abi/lib${core}_libretro_android.so" "lib/$abi/lib${core}_libretro_android.so"
  done
  touch "lib/$abi/liblibretrodroid.so"
done

# expect <pass|fail> <description> <args...>
expect() {
  wanted=$1
  description=$2
  shift 2
  got=pass
  "$script" "$@" >out 2>&1 || got=fail
  if [ "$got" != "$wanted" ]; then
    echo "FAIL: $description: $got, expected $wanted"
    cat out
    failures=$((failures + 1))
  fi
  if [ "$got" = fail ] && ! grep -q '^::error::' out; then
    echo "FAIL: $description: no error message"
    failures=$((failures + 1))
  fi
}

zip -q -r both.apk lib/arm64-v8a lib/x86_64
zip -q -r arm32.apk lib/armeabi-v7a
zip -q -r missing.apk lib/armeabi-v7a -x '*libtwo*'
zip -q none.apk app/src/main/jniLibs/x86_64/libone_libretro_android.so

expect pass "the two 64-bit ABIs" both.apk arm64-v8a x86_64
expect pass "the 32-bit ABI" arm32.apk armeabi-v7a
expect fail "an ABI too many" both.apk arm64-v8a
expect fail "an ABI missing" arm32.apk armeabi-v7a x86_64
expect fail "the wrong ABI" both.apk armeabi-v7a
expect fail "a core missing" missing.apk armeabi-v7a
expect fail "no native library" none.apk armeabi-v7a
expect fail "no such file" absent.apk armeabi-v7a

if [ "$failures" -ne 0 ]; then
  exit 1
fi
echo "check-apk-abis.sh: all tests passed"
