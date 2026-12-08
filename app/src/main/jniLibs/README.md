# Bundled Libretro cores

All cores are prebuilt binaries from LemuroidCores (`lemuroid_core_<name>`), vendored for `arm64-v8a` and `x86_64` only.

| Core | File | Systems | Licence |
|---|---|---|---|
| mGBA | `libmgba_libretro_android.so` | Game Boy Advance | MPL-2.0 |
| FCEUmm | `libfceumm_libretro_android.so` | NES | GPL-2.0 (not verified against the core sources) |
| Snes9x | `libsnes9x_libretro_android.so` | Super Nintendo | non-commercial Snes9x licence (not verified against the core sources) |
| Gambatte | `libgambatte_libretro_android.so` | Game Boy, Game Boy Color | GPL-2.0 (not verified against the core sources) |
| Genesis Plus GX | `libgenesis_plus_gx_libretro_android.so` | Mega Drive, Master System, Game Gear | not verified |

A core of a new system is added here and to `Core` in `rom/RomResolver.kt`; `KnownSystemsTest` fails when a known system has no core in both folders.
