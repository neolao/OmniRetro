#!/bin/sh
# Fails unless the APK holds the native libraries of exactly the given ABIs and every vendored core for each.
# Usage: check-apk-abis.sh <apk> <abi>...
set -eu

apk=$1
shift

if ! libraries=$(unzip -Z1 "$apk" 'lib/*'); then
  echo "::error::$apk cannot be read or holds no native library"
  exit 1
fi
found=$(printf '%s\n' "$libraries" | cut -d/ -f2 | sort -u)
expected=$(printf '%s\n' "$@" | sort -u)
if [ "$found" != "$expected" ]; then
  echo "::error::$apk holds the libraries of:" $found "- expected:" $expected
  exit 1
fi

for abi in "$@"; do
  cores=$(find "app/src/main/jniLibs/$abi" -name '*_libretro_android.so' | wc -l)
  if [ "$cores" -eq 0 ]; then
    echo "::error::no core is vendored for $abi"
    exit 1
  fi
  packed=$(printf '%s\n' "$libraries" | grep -c "^lib/$abi/.*_libretro_android\.so$" || true)
  if [ "$packed" -ne "$cores" ]; then
    echo "::error::$apk holds $packed cores for $abi - expected: $cores"
    exit 1
  fi
done
echo "$apk: every core for" $expected
