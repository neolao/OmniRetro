#!/bin/sh
# Rebuilds a core with our patch, for the three ABIs, into app/src/main/jniLibs.
# Called by the build-<core>.sh scripts: build-core.sh <repository> <commit> <patch> <folder of jni/> <library>
set -eu

repository=$1
commit=$2
patch=$3
folder=$4
library=$5

here=$(cd "$(dirname "$0")" && pwd)
libs="$here/../../app/src/main/jniLibs"
abis="arm64-v8a armeabi-v7a x86_64"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

git -C "$work" init -q
git -C "$work" fetch -q --depth 1 "$repository" "$commit"
git -C "$work" checkout -q FETCH_HEAD
git -C "$work" apply --ignore-whitespace "$here/$patch"

"$ANDROID_HOME/ndk/27.0.12077973/ndk-build" -C "$work/$folder/jni" -j "$(nproc)" \
    APP_ABI="$abis" APP_PLATFORM=android-23
for abi in $abis; do
    cp "$work/$folder/libs/$abi/libretro.so" "$libs/$abi/$library"
done
