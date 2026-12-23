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

`psx.tsv`, `segacd.tsv`, `pcecd.tsv` and `psp.tsv` are header-only: they hold the comment line and no data line. A PlayStation, Sega CD or PSP disc is titled by its serial (see Serial lists), a PC Engine CD one, or one whose serial is unknown, by its file name.

## Serial lists

`serial-psx.tsv`, `serial-segacd.tsv` and `serial-psp.tsv` map a disc's serial (`SLPS-01204`, `T-93175`, `ULUS-10041`) to its title. They come from the libretro-database Redump dats (`metadat/redump/`, licence CC-BY-SA-4.0), pinned at commit ede7f0e392cc58af98e9755363bafa3e0bc6bc01.

Regenerate: `python3 -I tools/gamedb/generate_serials.py [--disc-serials] "<dat file>" app/src/main/assets/gamedb/serial-psx.tsv "libretro/libretro-database@ede7f0e392cc58af98e9755363bafa3e0bc6bc01 metadat/redump/Sony - PlayStation.dat" CC-BY-SA-4.0`, with the dats `Sony - PlayStation`, `Sega - Mega-CD - Sega CD` and `Sony - PlayStation Portable` for `serial-psx`, `serial-segacd` and `serial-psp`; `--disc-serials` for the PlayStation and PSP lists, which keep only keys of the form `AAAA-ddddd` (what a disc carries): `AAAA-ddddd<anything>` counts as `AAAA-ddddd` when that base is not listed itself (`SLES-03137-T`), any other serial is left out. The script exits non-zero when a serial is empty or has a space, or a title has a tab.

Format: a `# source: ...; licence: ...` first line, then `SERIAL<TAB>title`, in the order of the dat. A game with several serials (comma separated in the dat) gives one line per serial, a game without serial none. When several games share a serial, the first one in the dat wins, a name without `(Rev` before the others; but a serial shared by games of different names (`T-93175`) or with no region in common (`4401`) is left out, since it would give a wrong title (so is, in the Sega CD list, the serial of a game that another region has without a serial, as `4407`), and one shared by the discs of a game loses its `(Disc N)`. `SerialDatabase` ignores a line that does not fit, and keeps the last line of a serial.

## Arcade list

`arcade.tsv` is not a No-Intro list: it comes from FinalBurn Neo's arcade dat (`dats/FinalBurn Neo (ClrMame Pro XML, Arcade only).dat`, https://github.com/libretro/FBNeo, non-commercial FBNeo licence), pinned at commit 6a9914e879aee2d269fd532b430df5d3e5ea4b01 (the dat file was downloaded from `master` on 2026-12-14; its version line reads 1.0.0.03).

Regenerate: `python3 -I tools/gamedb/generate_arcade.py <arcade.dat> app/src/main/assets/gamedb/arcade.tsv "libretro/FBNeo@6a9914e879aee2d269fd532b430df5d3e5ea4b01 dats/FinalBurn Neo (ClrMame Pro XML, Arcade only).dat" "non-commercial FBNeo licence (https://github.com/finalburnneo/FBNeo/blob/master/src/license.txt)"`. It exits non-zero when two game names have the same CRC.

One line per game that is not a BIOS set, with 8 tab-separated columns: the CRC32 of the lowercase romset name as 8 hexadecimal digits (ADR 033), the title, the romset name, the parent romset (empty for none), the BIOS romset the game needs by following its parents (empty for none, e.g. `neogeo`), the displayed picture width and height, and `h` or `v` for the orientation. The title is the second column, so `GameDatabase` reads it like the other lists; `ArcadeList` reads the other columns.
