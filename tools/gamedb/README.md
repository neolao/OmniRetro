# Game database

`app/src/main/assets/gamedb/<system>.tsv` maps a ROM CRC32 to its title. It comes from the libretro-database No-Intro dats
(https://github.com/libretro/libretro-database, licence CC-BY-SA-4.0), pinned at commit ede7f0e392cc58af98e9755363bafa3e0bc6bc01.

Regenerate: `python3 -I tools/gamedb/generate.py "metadat/no-intro/Nintendo - Game Boy Advance.dat" app/src/main/assets/gamedb/gba.tsv "libretro/libretro-database@ede7f0e392cc58af98e9755363bafa3e0bc6bc01 metadat/no-intro/Nintendo - Game Boy Advance.dat" CC-BY-SA-4.0`
