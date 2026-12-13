#!/bin/sh
# Installs the NDK and CMake versions the LibretroDroid fork pins in its build.gradle (ADR 032).
set -eu

gradle_file=third_party/LibretroDroid/libretrodroid/build.gradle
if [ ! -f "$gradle_file" ]; then
    echo "::error::third_party/LibretroDroid is missing: submodules were not checked out"
    exit 1
fi

ndk=$(sed -n 's/.*ndkVersion "\(.*\)".*/\1/p' "$gradle_file")
cmake=$(sed -n "s/.*version '\(3[^']*\)'.*/\1/p" "$gradle_file")
if [ -z "$ndk" ] || [ -z "$cmake" ]; then
    echo "::error::NDK or CMake version not found in $gradle_file"
    exit 1
fi

sdkmanager="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
yes | "$sdkmanager" --licenses >/dev/null || true
"$sdkmanager" "ndk;$ndk" "cmake;$cmake"
