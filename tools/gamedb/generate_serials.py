#!/usr/bin/env python3
"""Turns a Redump clrmamepro .dat file into the serial TSV the app reads, in file order. Format: see README.md."""
import re
import sys

GAME_NAME = re.compile(r'^\s*name "(.*)"\s*$')
GAME_SERIAL = re.compile(r'^\s*serial "(.*)"\s*$')
DISC_SERIAL = re.compile(r"^([A-Z]{4}-[0-9]{5})(.*)$")
DISC_MARK = re.compile(r" \(Disc [0-9]+\)")


def parse(lines):
    """The names of the games of each serial, in file order, and the names of the games without one."""
    names = {}
    without = set()
    in_game = False
    name = None
    for line in lines:
        if line.startswith("game ("):
            in_game = True
            name = None
            continue
        if not in_game:
            continue
        if name is None:
            name_match = GAME_NAME.match(line)
            if name_match is not None:
                name = name_match.group(1)
                without.add(name)
            continue
        serial_match = GAME_SERIAL.match(line)
        if serial_match is not None:
            without.discard(name)
            for serial in serial_match.group(1).split(","):
                names.setdefault(serial.strip(), []).append(name)
    return names, without


def region_known(names, without):
    """Without the serials whose game also exists in another region with no serial listed: the disc could be that one."""
    kept = {}
    for serial, games in names.items():
        others = [name for name in without if name.partition(" (")[0] == games[0].partition(" (")[0]]
        if all(regions(name) & regions(games[0]) for name in others):
            kept[serial] = games
    return kept


def disc_serials(names):
    """Only the serials a disc carries (AAAA-ddddd): AAAA-ddddd<anything> counts as its base when the base is not listed itself."""
    kept = {}
    for serial, games in names.items():
        match = DISC_SERIAL.match(serial)
        if match is None:
            continue
        base = match.group(1)
        if serial == base or base not in names:
            kept.setdefault(base, []).extend(games)
    return kept


def regions(name):
    """The regions of a name: the words of its first tag, "(USA, Europe)"."""
    tag = name.partition(" (")[2].partition(")")[0]
    return set(tag.split(", "))


def title_of(games):
    """The title of a serial that [games] share: None when it does not tell which game, or which region, the disc is."""
    if len({name.partition(" (")[0] for name in games}) > 1:
        return None
    if not set.intersection(*(regions(name) for name in games)):
        return None
    title = next((name for name in games if "(Rev" not in name), games[0])
    if len({tuple(DISC_MARK.findall(name)) for name in games}) > 1:
        return DISC_MARK.sub("", title)
    return title


def check(titles):
    for serial, title in titles.items():
        if serial == "" or " " in serial or "\t" in serial:
            sys.exit(f"invalid serial: {serial!r}")
        if "\t" in title:
            sys.exit(f"tab in the title of {serial}: {title!r}")


def main(argv):
    options = [arg for arg in argv[1:] if arg.startswith("--")]
    args = [arg for arg in argv[1:] if not arg.startswith("--")]
    if len(args) != 4 or options not in ([], ["--disc-serials"]):
        sys.exit("usage: generate_serials.py [--disc-serials] <input.dat> <output.tsv> <source repo@commit> <licence>")
    dat_path, tsv_path, source, licence = args
    with open(dat_path, encoding="utf-8") as dat:
        names, without = parse(dat)
    if options:
        # These serials differ from one region to the next.
        names = disc_serials(names)
    else:
        names = region_known(names, without)
    titles = {}
    for serial, games in names.items():
        title = title_of(games)
        if title is not None:
            titles[serial] = title
    check(titles)
    with open(tsv_path, "w", encoding="utf-8", newline="\n") as tsv:
        tsv.write(f"# source: {source}; licence: {licence}\n")
        for serial, title in titles.items():
            tsv.write(f"{serial}\t{title}\n")


main(sys.argv)
