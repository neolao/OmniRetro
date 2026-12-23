#!/bin/sh
# Rebuilds the Genesis Plus GX core with our patch. Usage: ANDROID_HOME=… tools/cores/build-genesis-plus-gx.sh
set -eu

# The commit of the core LemuroidCores 1.17.0 ships: another one could refuse the save states players have.
"$(dirname "$0")/build-core.sh" https://github.com/libretro/Genesis-Plus-GX \
    cecccacf767b1c8e86af3e315223b052a7f81b95 genesis_plus_gx.patch libretro libgenesis_plus_gx_libretro_android.so
