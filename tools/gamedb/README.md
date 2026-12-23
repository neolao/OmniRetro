# Game database

`app/src/main/assets/gamedb/<system>.tsv` maps a ROM CRC32 to its title. It comes from the libretro-database No-Intro dats
(https://github.com/libretro/libretro-database, licence CC-BY-SA-4.0), pinned at commit ede7f0e392cc58af98e9755363bafa3e0bc6bc01.

Regenerate: `python3 -I tools/gamedb/generate.py "metadat/no-intro/Nintendo - Game Boy Advance.dat" app/src/main/assets/gamedb/gba.tsv "libretro/libretro-database@ede7f0e392cc58af98e9755363bafa3e0bc6bc01 metadat/no-intro/Nintendo - Game Boy Advance.dat" CC-BY-SA-4.0`

The other cartridge systems use the same command with their dat (`Nintendo - Nintendo Entertainment System`, `Nintendo - Super Nintendo Entertainment System`, `Nintendo - Game Boy`, `Nintendo - Game Boy Color`, `Sega - Mega Drive - Genesis`, `Sega - Master System - Mark III`, `Sega - Game Gear`, `Nintendo - Nintendo DS`, `Atari - 2600`, `Atari - 7800`, `Atari - Lynx`, `NEC - PC Engine - TurboGrafx 16`, `SNK - Neo Geo Pocket`, `SNK - Neo Geo Pocket Color`, `Bandai - WonderSwan`, `Bandai - WonderSwan Color`, `Nintendo - Nintendo 64`) and output `nes`, `snes`, `gb`, `gbc`, `md`, `sms`, `gg`, `nds`, `atari2600`, `atari7800`, `lynx`, `pce`, `ngp`, `ngc`, `ws`, `wsc`, `n64`.
The NES dat lists each game headered (`.nes`, the CRC of the whole file, as the library computes it) and headerless (`.unh`).
The Atari 7800 and Lynx dats also list headered files; the library leaves their header out of the CRC (ADR 025), so only the headerless entries match. The PC Engine dat lists headerless dumps; the library leaves a 512-byte copier header out of the CRC. The Nintendo 64 dat lists the big-endian `.z64` dumps: a `.v64` or `.n64` file (other byte order) has another CRC and shows its file name.

## Format

One file per system. The first line may be a `# source: ...; licence: ...` comment. Every other line is
`CRC8HEX<TAB>title`: the ROM CRC32 as exactly 8 hexadecimal digits (leading zeros kept), a tab, then the title, in UTF-8.
Lines starting with `#` are comments. The app (`GameDatabase`) ignores a line that does not fit this format,
so `GameDatabaseTest` parses the shipped file and checks that no data line is dropped.

## Disc lists

`psx.tsv`, `segacd.tsv`, `pcecd.tsv` and `psp.tsv` are header-only: they hold the comment line and no data line, so a disc game is titled by its file name. Looking a disc up by its serial is backlog item 086.

## Arcade list

`arcade.tsv` is not a No-Intro list: it comes from FinalBurn Neo's arcade dat (`dats/FinalBurn Neo (ClrMame Pro XML, Arcade only).dat`, https://github.com/libretro/FBNeo, non-commercial FBNeo licence), pinned at commit 6a9914e879aee2d269fd532b430df5d3e5ea4b01 (the dat file was downloaded from `master` on 2026-12-14; its version line reads 1.0.0.03).

Regenerate: `python3 -I tools/gamedb/generate_arcade.py <arcade.dat> app/src/main/assets/gamedb/arcade.tsv "libretro/FBNeo@6a9914e879aee2d269fd532b430df5d3e5ea4b01 dats/FinalBurn Neo (ClrMame Pro XML, Arcade only).dat" "non-commercial FBNeo licence (https://github.com/finalburnneo/FBNeo/blob/master/src/license.txt)"`. It exits non-zero when two game names have the same CRC.

One line per game that is not a BIOS set, with 8 tab-separated columns: the CRC32 of the lowercase romset name as 8 hexadecimal digits (ADR 033), the title, the romset name, the parent romset (empty for none), the BIOS romset the game needs by following its parents (empty for none, e.g. `neogeo`), the displayed picture width and height, and `h` or `v` for the orientation. The title is the second column, so `GameDatabase` reads it like the other lists; `ArcadeList` reads the other columns.
