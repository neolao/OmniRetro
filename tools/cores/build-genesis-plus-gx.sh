#!/bin/sh
# Rebuilds the Genesis Plus GX core with our patch, for the three ABIs, into app/src/main/jniLibs.
# Usage: ANDROID_HOME=… tools/cores/build-genesis-plus-gx.sh
set -eu

# The commit of the core LemuroidCores 1.17.0 ships: another one could refuse the save states players have.
COMMIT=cecccacf767b1c8e86af3e315223b052a7f81b95
here=$(cd "$(dirname "$0")" && pwd)
libs="$here/../../app/src/main/jniLibs"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

git -C "$work" init -q
git -C "$work" fetch -q --depth 1 https://github.com/libretro/Genesis-Plus-GX "$COMMIT"
git -C "$work" checkout -q FETCH_HEAD
git -C "$work" apply --ignore-whitespace "$here/genesis_plus_gx.patch"

"$ANDROID_HOME/ndk/27.0.12077973/ndk-build" -C "$work/libretro/jni" -j "$(nproc)" \
    APP_ABI="arm64-v8a armeabi-v7a x86_64" APP_PLATFORM=android-23
for abi in arm64-v8a armeabi-v7a x86_64; do
    cp "$work/libretro/libs/$abi/libretro.so" "$libs/$abi/libgenesis_plus_gx_libretro_android.so"
done
