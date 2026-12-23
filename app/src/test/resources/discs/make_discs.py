#!/usr/bin/env python3
"""Builds the synthetic disc images of the tests (no real game data) and turns them into the .chd files next to this script.

Needs chdman. Run: python3 -I app/src/test/resources/discs/make_discs.py
Each image has 96 sectors (the small one 26): a text area, a random area (hunks that cannot be compressed), a zero area (hunks stored once and
referred to), and the file holding the serial after the first hunk. The tests do not need chdman, they read the .chd files.
"""
import os
import random
import struct
import subprocess
import sys
import tempfile
import zlib

SECTORS = 96
ROOT_DIR_LBA = 18
SYNC = bytes([0]) + bytes([255] * 10) + bytes([0])

EDC_LUT = []
ECC_F = [0] * 256
ECC_B = [0] * 256
for i in range(256):
    j = (i << 1) ^ (0x11D if i & 0x80 else 0)
    ECC_F[i] = j & 0xFF
    ECC_B[i ^ j & 0xFF] = i
    edc = i
    for _ in range(8):
        edc = (edc >> 1) ^ (0xD8018001 if edc & 1 else 0)
    EDC_LUT.append(edc)


def edc(data):
    value = 0
    for byte in data:
        value = (value >> 8) ^ EDC_LUT[(value ^ byte) & 0xFF]
    return struct.pack("<I", value)


def ecc(sector, major_count, minor_count, major_mult, minor_inc, dest):
    size = major_count * minor_count
    for major in range(major_count):
        index = (major >> 1) * major_mult + (major & 1)
        a = b = 0
        for _ in range(minor_count):
            temp = sector[0xC + index]
            index += minor_inc
            if index >= size:
                index -= size
            a ^= temp
            b ^= temp
            a = ECC_F[a]
        a = ECC_B[ECC_F[a] ^ b]
        sector[dest + major] = a
        sector[dest + major + major_count] = a ^ b


def with_ecc(sector):
    ecc(sector, 86, 24, 2, 86, 0x81C)
    ecc(sector, 52, 43, 86, 88, 0x8C8)


def address(lba):
    frames = lba + 150
    bcd = lambda n: (n // 10) << 4 | n % 10
    return bytes([bcd(frames // 4500), bcd(frames // 75 % 60), bcd(frames % 75)])


def mode1_sector(lba, data):
    sector = bytearray(SYNC + address(lba) + b"\x01" + data + bytes(4 + 8 + 276))
    sector[0x810:0x814] = edc(bytes(sector[0:0x810]))
    with_ecc(sector)
    return bytes(sector)


def mode2_form1_sector(lba, data, valid_ecc):
    subheader = bytes([0, 0, 8, 0]) * 2
    sector = bytearray(SYNC + address(lba) + b"\x02" + subheader + data + bytes(4 + 276))
    if not valid_ecc:
        sector[0x818:] = bytes([0x5A] * (2352 - 0x818))
        return bytes(sector)
    sector[0x818:0x81C] = edc(bytes(sector[0x10:0x818]))
    header = bytes(sector[12:16])
    sector[12:16] = bytes(4)
    with_ecc(sector)
    sector[12:16] = header
    return bytes(sector)


def directory_record(name, lba, size, folder=False):
    name = name.encode()
    length = 33 + len(name)
    length += length % 2
    record = bytearray(length)
    record[0] = length
    record[2:6] = struct.pack("<I", lba)
    record[6:10] = struct.pack(">I", lba)
    record[10:14] = struct.pack("<I", size)
    record[14:18] = struct.pack(">I", size)
    record[25] = 2 if folder else 0
    record[32] = len(name)
    record[33:33 + len(name)] = name
    return bytes(record)


def directory_sectors(records, sector_count):
    """The records packed into sector_count sectors, none cut across two sectors."""
    sectors = [bytearray() for _ in range(sector_count)]
    current = 0
    for record in records:
        if len(sectors[current]) + len(record) > 2048:
            current += 1
        sectors[current] += record
    return [bytes(s).ljust(2048, b"\0") for s in sectors]


def text_sector(text, seed):
    rng = random.Random(seed)
    words = ["alpha", "bravo", "charlie", "delta", "echo", "foxtrot", "golf", "hotel"]
    body = text + " " + " ".join(rng.choice(words) for _ in range(400))
    return body.encode().ljust(2048, b"\0")[:2048]


def filesystem(root_files):
    """The 2048-byte sectors of a volume: system area, volume descriptor, a two-sector root directory, then the files.

    root_files: list of (name, lba, size) for the real files; sixty filler entries push the real ones
    into the second sector of the root directory.
    """
    sectors = [bytes(2048) for _ in range(SECTORS)]
    sectors[0] = text_sector("SYSTEM AREA", 1)
    records = [directory_record("FILLER%02d.TXT;1" % n, 20, 2048) for n in range(60)]
    records += [directory_record(name, lba, size) for name, lba, size in root_files]
    directory = directory_sectors(records, 2)
    pvd = bytearray(2048)
    pvd[0] = 1
    pvd[1:6] = b"CD001"
    pvd[6] = 1
    pvd[156:190] = directory_record("\0", ROOT_DIR_LBA, 4096, True)[:34].ljust(34, b"\0")
    pvd[156] = 34
    terminator = bytearray(2048)
    terminator[0] = 255
    terminator[1:6] = b"CD001"
    sectors[16] = bytes(pvd)
    sectors[17] = bytes(terminator)
    sectors[18], sectors[19] = directory
    return sectors


def fill_areas(sectors):
    rng = random.Random(7)
    for lba in range(20, 24):
        sectors[lba] = text_sector("FILLER TEXT %d" % lba, lba)
    for lba in range(24, 32):
        sectors[lba] = bytes(rng.randrange(256) for _ in range(2048))
    # sectors 32 to 51 stay zero
    for lba in range(56, SECTORS):
        sectors[lba] = bytes((lba + i) % 251 for i in range(2048))


def psx_sectors(system_cnf):
    sectors = filesystem(
        [("SYSTEM.CNF;1", 55, len(system_cnf)), ("SLUS_012.34;1", 52, 6144)]
    )
    fill_areas(sectors)
    for lba in range(52, 55):
        sectors[lba] = text_sector("EXECUTABLE", lba)
    sectors[55] = system_cnf.ljust(2048, b"\0")
    return sectors


def small_psx_sectors(system_cnf):
    """26 sectors, for the formats whose files are not compressed (the file would be too big): SYSTEM.CNF in the fourth hunk."""
    sectors = filesystem([("SYSTEM.CNF;1", 24, len(system_cnf))])[:26]
    sectors[20] = text_sector("FILLER TEXT", 20)
    sectors[24] = system_cnf.ljust(2048, b"\0")
    sectors[25] = bytes((25 + i) % 251 for i in range(2048))
    return sectors


def psp_sectors():
    data = b"ULUS10041|0000|1.00|"
    sectors = filesystem([("UMD_DATA.BIN;1", 55, len(data))])
    fill_areas(sectors)
    sectors[55] = data.ljust(2048, b"\0")
    return sectors


def segacd_sectors():
    header = bytearray(2048)
    header[0:16] = b"SEGADISCSYSTEM  "
    header[0x100:0x110] = b"SEGA MEGA DRIVE "
    header[0x180:0x190] = b"GM MK-4407 -00  "
    sectors = [bytes(2048) for _ in range(SECTORS)]
    fill_areas(sectors)
    sectors[0] = bytes(header)
    return sectors


def write(path, data):
    with open(path, "wb") as out:
        out.write(data)


def chd(work, name, bin_name, cue_type, extra, out_dir):
    cue = os.path.join(work, name + ".cue")
    write(cue, ('FILE "%s" BINARY\n  TRACK 01 %s\n    INDEX 01 00:00:00\n' % (bin_name, cue_type)).encode())
    target = os.path.join(out_dir, name + ".chd")
    if os.path.exists(target):
        os.remove(target)
    subprocess.run(["chdman", "createcd", "-i", cue, "-o", target] + extra, check=True, stdout=subprocess.DEVNULL)


def main():
    out_dir = os.path.dirname(os.path.abspath(__file__))
    cnf = b"BOOT = cdrom:\\SLUS_012.34;1\r\nTCB = 4\r\nEVENT = 10\r\nSTACK = 801FFF00\r\n"
    psx = psx_sectors(cnf)
    psx_raw = b"".join(mode2_form1_sector(lba, data, valid_ecc=lba % 5 != 0) for lba, data in enumerate(psx))
    small = small_psx_sectors(cnf)
    small_raw = b"".join(mode2_form1_sector(lba, data, valid_ecc=True) for lba, data in enumerate(small))
    rng = random.Random(11)
    random_frames = [bytes(rng.randrange(256) for _ in range(2352)) for _ in range(8)]
    mixed_raw = b"".join(random_frames) + b"".join(mode2_form1_sector(lba, small[lba], True) for lba in range(8, 16))
    segacd = segacd_sectors()
    segacd_raw = b"".join(mode1_sector(lba, data) for lba, data in enumerate(segacd))
    with tempfile.TemporaryDirectory() as work:
        write(os.path.join(work, "psx.bin"), psx_raw)
        write(os.path.join(work, "small.bin"), small_raw)
        write(os.path.join(work, "mixed.bin"), mixed_raw)
        write(os.path.join(work, "psp.iso"), b"".join(psp_sectors()))
        write(os.path.join(work, "segacd.bin"), segacd_raw)
        write(os.path.join(work, "segacd2048.iso"), b"".join(segacd))
        chd(work, "psx-cdlz", "psx.bin", "MODE2/2352", ["-c", "cdlz"], out_dir)
        chd(work, "psx-cdzl", "psx.bin", "MODE2/2352", ["-c", "cdzl"], out_dir)
        chd(work, "psx-none", "small.bin", "MODE2/2352", ["-c", "none", "-hs", "4896"], out_dir)
        chd(work, "psx-cdfl", "small.bin", "MODE2/2352", ["-c", "cdfl"], out_dir)
        chd(work, "psx-hunk-2-frames", "psx.bin", "MODE2/2352", ["-c", "cdlz", "-hs", "4896"], out_dir)
        chd(work, "psx-hunk-27-frames", "psx.bin", "MODE2/2352", ["-c", "cdlz", "-hs", "66096"], out_dir)
        chd(work, "psx-stored-hunk", "mixed.bin", "MODE2/2352", ["-c", "cdlz"], out_dir)
        chd(work, "psp", "psp.iso", "MODE1/2048", ["-c", "cdlz"], out_dir)
        chd(work, "segacd-mode1", "segacd.bin", "MODE1/2352", ["-c", "cdlz"], out_dir)
        chd(work, "segacd-2048", "segacd2048.iso", "MODE1/2048", ["-c", "cdzl"], out_dir)
    print("mixed 0 %08X" % zlib.crc32(random_frames[0][24:24 + 2048]))
    print("mixed 9 %08X" % zlib.crc32(small[9]))
    for name, sector_list in (("small", small), ("psx", psx), ("psp", psp_sectors()), ("segacd", segacd)):
        for lba in (0, 20, 24, 40, 55, 95):
            if lba >= len(sector_list):
                continue
            print(name, lba, "%08X" % zlib.crc32(sector_list[lba]))


main()
