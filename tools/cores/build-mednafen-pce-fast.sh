#!/bin/sh
# Rebuilds the Mednafen PCE Fast core with our patch. Usage: ANDROID_HOME=… tools/cores/build-mednafen-pce-fast.sh
set -eu

# The commit of the buildbot nightly shipped before our patch: another one could refuse the save states players have.
# Another one must also still load syscard3.pce by default: the app requires that BIOS and hides the option choosing it.
"$(dirname "$0")/build-core.sh" https://github.com/libretro/beetle-pce-fast-libretro \
    2e08e70fdb558ad865b738d48ffab5b03c4716e7 mednafen_pce_fast.patch . libmednafen_pce_fast_libretro_android.so
