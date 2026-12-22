#!/bin/sh
# Fails when the code of the Google Drive sync or of Google Play Services is in the APK: the standard build, the one released, must hold none.
# Usage: check-no-drive.sh <apk>
set -eu

apk=$1

if ! unzip -Z1 "$apk" | grep -q '^classes.*\.dex$'; then
  echo "::error::$apk cannot be read or holds no code"
  exit 1
fi
if unzip -p "$apk" 'classes*.dex' | grep -aqE 'oauth2\.googleapis\.com|googleapis\.com/drive|com/google/android/gms'; then
  echo "::error::$apk holds Google Drive or Google Play Services code"
  exit 1
fi
echo "$apk: no Google Drive code"
