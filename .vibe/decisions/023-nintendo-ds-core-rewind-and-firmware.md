---
date: 2026-12-08
status: superseded by 024 (screen layout only)
---
# Nintendo DS: buildbot core, no rewind, firmware matched by name and size
**Context:** Adding the Nintendo DS (item 054) with the melonDS DS core, whose save states are several MB and whose firmware dump differs on every console.
**Decision:** The core is the libretro buildbot `melondsds` nightly (the build Lemuroid's own update script fetches), renamed like the other vendored cores. Rewind is decided per system by one pure predicate; the DS does not rewind, and only rewinding systems need a snapshot size row. A BIOS catalog entry may have no CRC: `firmware.bin` is matched by name and size only. The screen layout core options are pinned to top-bottom and hidden, so the picture keeps the fixed 256x384 shape (ADR 009).
**Reason:** The 64 MB rewind ring would hold only a second or two of DS play at a per-frame cost; the firmware holds per-console user settings and MAC address, so no single CRC exists; a layout change would change the core geometry the fixed surface buffer relies on.
**Rejected alternatives:** a short DS rewind (little value, costs fluidity); a list of known firmware CRCs (every console differs); offering the layout options now (breaks the picture shape, belongs to item 033); DeSmuME, melonDS (legacy port) and NooDS cores (user choice).
