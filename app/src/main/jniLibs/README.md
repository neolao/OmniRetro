# Bundled Libretro cores

The cores are prebuilt binaries, vendored for `arm64-v8a`, `x86_64` and `armeabi-v7a`: from LemuroidCores 1.17.0 (`lemuroid_core_<name>`) except where the table says otherwise. Genesis Plus GX (ADR 046) and Mednafen PCE Fast (ADR 048) are the only ones we change and build.

The dates in the table are those of the 64-bit files. The `armeabi-v7a` files of the libretro buildbot cores are the nightlies of 2026-12-21 (PPSSPP: 2026-12-22); those of LemuroidCores have the same version as the 64-bit ones.

| Core | File | Systems | Licence |
|---|---|---|---|
| mGBA | `libmgba_libretro_android.so` | Game Boy Advance, and Game Boy and Game Boy Color when chosen | MPL-2.0 |
| FCEUmm | `libfceumm_libretro_android.so` | NES | GPL-2.0 (not verified against the core sources) |
| Snes9x | `libsnes9x_libretro_android.so` | Super Nintendo | non-commercial Snes9x licence (not verified against the core sources) |
| Gambatte | `libgambatte_libretro_android.so` | Game Boy, Game Boy Color | GPL-2.0 (not verified against the core sources) |
| Genesis Plus GX | `libgenesis_plus_gx_libretro_android.so` | Mega Drive, Sega CD, Master System, Game Gear | not verified; built by us from the commit LemuroidCores 1.17.0 ships (`cecccacf`) with `tools/cores/genesis_plus_gx.patch`: `tools/cores/build-genesis-plus-gx.sh` rebuilds the three files |
| melonDS DS | `libmelondsds_libretro_android.so` | Nintendo DS | GPL-3.0 (not verified against the core sources); libretro buildbot nightly `melondsds_libretro_android.so` of 2026-12-08, not LemuroidCores |
| Stella | `libstella_libretro_android.so` | Atari 2600 | GPL-2.0 (not verified against the core sources); libretro buildbot nightly of 2026-12-09, not LemuroidCores |
| ProSystem | `libprosystem_libretro_android.so` | Atari 7800 | GPL-2.0 (not verified against the core sources); libretro buildbot nightly of 2026-12-09, not LemuroidCores |
| Handy | `libhandy_libretro_android.so` | Atari Lynx | zlib (not verified against the core sources); libretro buildbot nightly of 2026-12-09, not LemuroidCores |
| Mednafen PCE Fast | `libmednafen_pce_fast_libretro_android.so` | PC Engine, PC Engine CD | GPL-2.0 (not verified against the core sources); built by us from the commit of the libretro buildbot nightly of 2026-12-12 (`2e08e70`) with `tools/cores/mednafen_pce_fast.patch`: `tools/cores/build-mednafen-pce-fast.sh` rebuilds the three files |
| Mednafen NGP | `libmednafen_ngp_libretro_android.so` | Neo Geo Pocket, Neo Geo Pocket Color | GPL-2.0 (not verified against the core sources); libretro buildbot nightly of 2026-12-12, not LemuroidCores |
| Mednafen WonderSwan | `libmednafen_wswan_libretro_android.so` | WonderSwan, WonderSwan Color | GPL-2.0 (not verified against the core sources); libretro buildbot nightly of 2026-12-12, not LemuroidCores |
| FinalBurn Neo | `libfbneo_libretro_android.so` | Arcade | non-commercial FBNeo licence (https://github.com/finalburnneo/FBNeo/blob/master/src/license.txt); libretro buildbot nightly of 2026-12-14, not LemuroidCores |
| PCSX ReARMed | `libpcsx_rearmed_libretro_android.so` | PlayStation | GPL-2.0 (not verified against the core sources); version "PCSX-ReARMed r25l-80-g228c14e1" |
| Mupen64Plus-Next (GLES3) | `libmupen64plus_next_gles3_libretro_android.so` | Nintendo 64 | GPL-2.0 (not verified against the core sources); version "2.8-Vulkan 222acbd" |
| PPSSPP | `libppsspp_libretro_android.so` | PSP | GPL-2.0 (not verified against the core sources); libretro buildbot nightly of 2026-12-15, not LemuroidCores |

A core of a new system is added here and to `Core` in `rom/RomResolver.kt`; `KnownSystemsTest` fails when a known system has no core in one of the three folders.

The PSP core reads fonts and a compatibility list from `PPSSPP/` in its system directory: `../assets/ppsspp.zip` is the libretro buildbot `assets/system/PPSSPP.zip` of 2026-12-16 (sha256 `4c4c4fad...df90`, 181 entries under a top-level `PPSSPP/` folder), unpacked at the first PSP launch.
