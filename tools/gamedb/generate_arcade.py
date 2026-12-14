#!/usr/bin/env python3
"""Turns FBNeo's arcade clrmamepro XML dat into app/src/main/assets/gamedb/arcade.tsv. Format: see README.md."""
import sys
import xml.etree.ElementTree as ET
import zlib


def name_crc(name):
    return format(zlib.crc32(name.lower().encode("utf-8")), "08X")


def bios_of(game, games):
    """The BIOS set the game needs: the first set of its romof chain that is a BIOS, or empty."""
    seen = set()
    name = game.get("romof")
    while name is not None and name not in seen:
        seen.add(name)
        parent = games.get(name)
        if parent is None:
            return ""
        if parent.get("isbios") == "yes":
            return name
        name = parent.get("romof")
    return ""


def rows(root):
    games = {game.get("name"): game for game in root.iter("game")}
    result = {}
    for name, game in games.items():
        if game.get("isbios") == "yes":
            continue
        crc = name_crc(name)
        if crc in result:
            sys.exit(f"CRC collision between {result[crc][2]} and {name}")
        video = game.find("video")
        if video is None:
            sys.exit(f"{name} has no video element")
        title = game.findtext("description")
        orientation = "v" if video.get("orientation") == "vertical" else "h"
        result[crc] = (crc, title, name, game.get("cloneof", ""), bios_of(game, games),
                       video.get("width"), video.get("height"), orientation)
    return result


def main(argv):
    if len(argv) != 5:
        sys.exit("usage: generate_arcade.py <arcade.dat> <output.tsv> <source repo@commit> <licence>")
    dat_path, tsv_path, source, licence = argv[1:]
    result = rows(ET.parse(dat_path).getroot())
    with open(tsv_path, "w", encoding="utf-8", newline="\n") as tsv:
        tsv.write(f"# source: {source}; licence: {licence}\n")
        for crc in sorted(result):
            tsv.write("\t".join(result[crc]) + "\n")
    print(f"{len(result)} games")


main(sys.argv)
