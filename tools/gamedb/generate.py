#!/usr/bin/env python3
"""Turns a libretro clrmamepro .dat file into the TSV the app reads, sorted by CRC. Format: see README.md."""
import re
import sys

ROM_CRC = re.compile(r'^\s*rom \(.*\bcrc ([0-9A-Fa-f]{8})\b')
GAME_NAME = re.compile(r'^\s*name "(.*)"\s*$')


def parse(lines):
    titles = {}
    in_game = False
    name = None
    for line in lines:
        if line.startswith("game ("):
            in_game = True
            name = None
        elif in_game and name is None and GAME_NAME.match(line):
            name = GAME_NAME.match(line).group(1)
        elif in_game and name is not None and ROM_CRC.match(line):
            crc = ROM_CRC.match(line).group(1).upper()
            if crc not in titles or name < titles[crc]:
                titles[crc] = name
    return titles


def main(argv):
    if len(argv) != 5:
        sys.exit("usage: generate.py <input.dat> <output.tsv> <source repo@commit> <licence>")
    dat_path, tsv_path, source, licence = argv[1:]
    with open(dat_path, encoding="utf-8") as dat:
        titles = parse(dat)
    with open(tsv_path, "w", encoding="utf-8", newline="\n") as tsv:
        tsv.write(f"# source: {source}; licence: {licence}\n")
        for crc in sorted(titles):
            tsv.write(f"{crc}\t{titles[crc]}\n")


main(sys.argv)
